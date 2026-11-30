package com.example.ui.screens

import com.example.data.local.NoteEntity
import com.example.data.local.StudyCardEntity
import java.security.MessageDigest
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.random.Random

data class StudyCardItem(
    val cardKey: String,
    val noteId: Long?,
    val subjectId: Long?,
    val question: String,
    val answer: String,
    val strength: Int = 0,
    val isCustom: Boolean = false,
    val wrongOptions: List<String> = emptyList()
)

data class QuizQuestionItem(
    val cardKey: String,
    val prompt: String,
    val correctAnswer: String,
    val options: List<String>,
    val isTrueFalse: Boolean,
    val card: StudyCardItem
)

object StudyMaterialBuilder {

    fun extractCardsFromNote(
        note: NoteEntity,
        persistedCardsByKey: Map<String, StudyCardEntity> = emptyMap()
    ): List<StudyCardItem> {
        val extracted = mutableListOf<StudyCardItem>()
        val seenQuestions = mutableSetOf<String>()
        val lines = note.content.lines()

        fun addCandidate(rawQuestion: String, rawAnswer: String) {
            val q = cleanStudyMarkdown(rawQuestion)
            val a = cleanStudyMarkdown(rawAnswer)
            if (q.length < 2 || a.isEmpty()) return
            val normKey = "${q.lowercase()}::${a.lowercase()}"
            if (!seenQuestions.add(normKey)) return
            val cardKey = stableCardKey(noteId = note.id, question = q, answer = a)
            val existing = persistedCardsByKey[cardKey]
            extracted.add(
                StudyCardItem(
                    cardKey = cardKey,
                    noteId = note.id,
                    subjectId = note.subjectId,
                    question = q,
                    answer = a,
                    strength = existing?.strength ?: 0,
                    isCustom = existing?.isCustom ?: false,
                    wrongOptions = existing?.wrongOptions ?: emptyList()
                )
            )
        }

        // 1. Extract "Q: ... / A: ..." multi-line blocks and inline "Q: ... / A: ..."
        var idx = 0
        val consumedLineIndices = mutableSetOf<Int>()
        while (idx < lines.size) {
            val trimmed = lines[idx].trim()
            val inlineQaMatch = Regex("(?i)^Q:\\s*(.+?)\\s*/\\s*A:\\s*(.+)$").find(trimmed)
            if (inlineQaMatch != null) {
                addCandidate(inlineQaMatch.groupValues[1], inlineQaMatch.groupValues[2])
                consumedLineIndices.add(idx)
                idx++
                continue
            }

            val qMatch = Regex("(?i)^Q:\\s*(.+)$").find(trimmed)
            if (qMatch != null) {
                val questionLines = mutableListOf(qMatch.groupValues[1].trim())
                var scan = idx + 1
                var answerStartIdx = -1
                while (scan < lines.size) {
                    val nextTrimmed = lines[scan].trim()
                    if (nextTrimmed.matches(Regex("(?i)^A:\\s*.*$"))) {
                        answerStartIdx = scan
                        break
                    }
                    if (nextTrimmed.matches(Regex("(?i)^Q:\\s*.*$")) || nextTrimmed.isEmpty()) {
                        break
                    }
                    questionLines.add(nextTrimmed)
                    scan++
                }
                if (answerStartIdx != -1) {
                    val aFirst = lines[answerStartIdx].trim().replaceFirst(Regex("(?i)^A:\\s*"), "")
                    val answerLines = mutableListOf<String>()
                    if (aFirst.isNotBlank()) answerLines.add(aFirst)
                    var aScan = answerStartIdx + 1
                    while (aScan < lines.size) {
                        val nextTrimmed = lines[aScan].trim()
                        if (nextTrimmed.isEmpty() ||
                            nextTrimmed.matches(Regex("(?i)^Q:\\s*.*$")) ||
                            nextTrimmed.matches(Regex("(?i)^A:\\s*.*$")) ||
                            nextTrimmed.startsWith("#")
                        ) {
                            break
                        }
                        answerLines.add(nextTrimmed)
                        aScan++
                    }
                    val fullQ = questionLines.joinToString(" ").trim()
                    val fullA = answerLines.joinToString(" ").trim()
                    if (fullQ.isNotEmpty() && fullA.isNotEmpty()) {
                        addCandidate(fullQ, fullA)
                        for (c in idx until aScan) consumedLineIndices.add(c)
                    }
                    idx = aScan
                    continue
                }
            }
            idx++
        }

        // 2. Extract "Term: definition" lines and "**Bold term** followed by sentence"
        lines.forEachIndexed { lineIdx, rawLine ->
            if (lineIdx in consumedLineIndices) return@forEachIndexed
            val strippedPrefix = rawLine.trim()
                .replaceFirst(Regex("^- \\[[ xX]]\\s*"), "")
                .replaceFirst(Regex("^[-*•]\\s+"), "")
                .replaceFirst(Regex("^\\d+\\.\\s+"), "")
                .trim()
            if (strippedPrefix.isEmpty()) return@forEachIndexed
            if (strippedPrefix.startsWith("#")) return@forEachIndexed

            // Pattern A: "**Bold term**: definition" or "**Bold term** - definition" or "**Bold term** definition"
            val boldMatch = Regex("^\\*\\*([^*\\n]{2,80})\\*\\*\\s*(?::|-|–|—|\\sis\\s|\\sare\\s)?\\s*(.+)$")
                .find(strippedPrefix)
            if (boldMatch != null) {
                val term = boldMatch.groupValues[1].trim()
                val rest = boldMatch.groupValues[2].trim()
                if (term.isNotEmpty() && rest.length >= 4) {
                    addCandidate(term, rest)
                    return@forEachIndexed
                }
            }

            // Pattern B: "Term: definition" (exclude URLs and standalone Q:/A:)
            val colonIdx = strippedPrefix.indexOf(':')
            if (colonIdx in 2..64) {
                val term = strippedPrefix.substring(0, colonIdx).trim()
                val definition = strippedPrefix.substring(colonIdx + 1).trim()
                val lowerTerm = term.lowercase()
                val isUrl = definition.startsWith("//") || lowerTerm == "http" || lowerTerm == "https"
                val isQa = lowerTerm == "q" || lowerTerm == "a"
                val hasTooManySpaces = term.split(Regex("\\s+")).size > 7
                if (!isUrl && !isQa && !hasTooManySpaces && definition.length >= 3) {
                    addCandidate(term, definition)
                }
            }
        }

        return extracted
    }

    fun buildStudyDeck(
        notes: List<NoteEntity>,
        persistedCards: List<StudyCardEntity>,
        random: Random = Random.Default
    ): List<StudyCardItem> {
        val persistedByKey = persistedCards.associateBy { it.cardKey }
        val noteIds = notes.map { it.id }.toSet()

        val extracted = notes.flatMap { note ->
            extractCardsFromNote(note = note, persistedCardsByKey = persistedByKey)
        }

        val existingKeys = extracted.map { it.cardKey }.toMutableSet()
        val customCards = persistedCards
            .filter { card ->
                card.isCustom &&
                    (card.noteId == null || card.noteId in noteIds) &&
                    existingKeys.add(card.cardKey)
            }
            .map { card ->
                StudyCardItem(
                    cardKey = card.cardKey,
                    noteId = card.noteId,
                    subjectId = card.subjectId,
                    question = card.question,
                    answer = card.answer,
                    strength = card.strength,
                    isCustom = true,
                    wrongOptions = card.wrongOptions
                )
            }

        val combined = extracted + customCards
        // Prefer weak cards (lower strength first), shuffling within equal strength bands
        return combined
            .groupBy { it.strength.coerceIn(0, 5) }
            .toSortedMap()
            .values
            .flatMap { band -> band.shuffled(random) }
    }

    fun buildQuizQuestions(
        cards: List<StudyCardItem>,
        shuffleOrder: Boolean = false,
        random: Random = Random.Default
    ): List<QuizQuestionItem> {
        if (cards.isEmpty()) return emptyList()
        val orderedCards = if (shuffleOrder) cards.shuffled(random) else cards
        val allDistinctAnswers = cards.map { it.answer.trim() }.filter { it.isNotEmpty() }.distinct()

        return orderedCards.mapIndexed { index, card ->
            val explicitDistractors = card.wrongOptions
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(card.answer.trim(), ignoreCase = true) }
                .distinct()

            val siblingDistractors = allDistinctAnswers
                .filter { !it.equals(card.answer.trim(), ignoreCase = true) }
                .filter { sibling -> explicitDistractors.none { it.equals(sibling, ignoreCase = true) } }
                .shuffled(random)

            val combinedDistractors = (explicitDistractors + siblingDistractors).take(3)

            if (combinedDistractors.size >= 3) {
                val options = (listOf(card.answer.trim()) + combinedDistractors).shuffled(random)
                QuizQuestionItem(
                    cardKey = card.cardKey,
                    prompt = card.question,
                    correctAnswer = card.answer.trim(),
                    options = options,
                    isTrueFalse = false,
                    card = card
                )
            } else {
                // Fall back to True/False when fewer than 3 distinct wrong neighbors exist
                val candidateFalseAnswer = siblingDistractors.firstOrNull() ?: explicitDistractors.firstOrNull()
                val makeTrue = candidateFalseAnswer == null || (index % 2 == 0)
                val shownAnswer = if (makeTrue) card.answer.trim() else candidateFalseAnswer!!
                val expected = if (makeTrue) "True" else "False"
                QuizQuestionItem(
                    cardKey = card.cardKey,
                    prompt = "True or False:\n${card.question} — $shownAnswer",
                    correctAnswer = expected,
                    options = listOf("True", "False"),
                    isTrueFalse = true,
                    card = card
                )
            }
        }
    }

    /**
     * Re-inserts a missed flashcard 3 cards ahead (or at the end if fewer than 3 cards remain).
     */
    fun <T> insertAgainCardAtOffset3(remainingQueue: List<T>, currentCard: T): List<T> {
        if (remainingQueue.isEmpty()) return listOf(currentCard)
        val insertIndex = 3.coerceAtMost(remainingQueue.size)
        return remainingQueue.toMutableList().apply {
            add(insertIndex, currentCard)
        }
    }

    /**
     * Computes current consecutive daily study streak ending today (or yesterday if not studied yet today).
     */
    fun computeStudyStreak(
        dateIsos: List<String>,
        today: LocalDate = LocalDate.now()
    ): Int {
        val dates = dateIsos.mapNotNull { raw ->
            runCatching { LocalDate.parse(raw.trim(), DateTimeFormatter.ISO_LOCAL_DATE) }.getOrNull()
        }.toSet()
        if (dates.isEmpty()) return 0

        var cursor = when {
            today in dates -> today
            today.minusDays(1) in dates -> today.minusDays(1)
            else -> return 0
        }
        var streak = 0
        while (cursor in dates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun cleanStudyMarkdown(raw: String): String {
        var text = raw.trim()
        text = text.replace(Regex("==(?:amber|mint|sky|rose):(.*?)=="), "$1")
        text = text.replace(Regex("==(.*?)=="), "$1")
        text = text.replace(Regex("\\*\\*(.*?)\\*\\*"), "$1")
        text = text.replace(Regex("\\*(.*?)\\*"), "$1")
        return text.trim()
    }

    fun stableCardKey(noteId: Long?, question: String, answer: String): String {
        val seed = "${noteId ?: 0L}|${question.trim().lowercase()}|${answer.trim().lowercase()}"
        val digest = MessageDigest.getInstance("SHA-256").digest(seed.toByteArray(Charsets.UTF_8))
        return digest.take(16).joinToString("") { "%02x".format(it) }
    }
}
