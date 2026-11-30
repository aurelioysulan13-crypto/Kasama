package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.appcheck.FirebaseAppCheck
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

private const val TAG = "ReviewAiGenerator"

@Serializable
data class AiFlashcardDraft(
    val question: String,
    val answer: String
)

@Serializable
data class AiQuizQuestionDraft(
    val question: String,
    val correctAnswer: String,
    val wrongAnswers: List<String> = emptyList()
)

@Serializable
data class GeneratedStudyBatch(
    val flashcards: List<AiFlashcardDraft> = emptyList(),
    val quizQuestions: List<AiQuizQuestionDraft> = emptyList()
)

class ReviewAiGenerator {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val studyMaterialSchema = Schema.obj(
        properties = mapOf(
            "flashcards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Clear, concise study prompt or question"),
                        "answer" to Schema.string(description = "Accurate, concise answer grounded in the note")
                    )
                ),
                description = "3 to 6 additional flashcards distilled from the note"
            ),
            "quizQuestions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "Multiple choice question testing understanding"),
                        "correctAnswer" to Schema.string(description = "The single correct answer"),
                        "wrongAnswers" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 3 plausible but clearly incorrect distractors"
                        )
                    )
                ),
                description = "2 to 4 multiple-choice questions based on the note"
            )
        )
    )

    private val firebaseApp: FirebaseApp by lazy {
        FirebaseApp.getInstance()
    }

    private val model by lazy {
        val config = generationConfig {
            responseMimeType = "application/json"
            responseSchema = studyMaterialSchema
        }
        Firebase.ai(app = firebaseApp).generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = config
        )
    }

    suspend fun generateFromNoteText(
        setTitle: String,
        noteText: String
    ): Result<GeneratedStudyBatch> {
        val trimmed = noteText.trim()
        if (trimmed.isEmpty()) {
            return Result.failure(IllegalArgumentException("Add some content to your notes before generating study items."))
        }

        val clippedContent = if (trimmed.length > 10_000) trimmed.take(10_000) else trimmed
        val prompt = """
            You are helping a student review their own study notes titled "$setTitle".
            Generate helpful, accurate study material grounded strictly in the note content below:
            - 3 to 6 concise flashcards (question and answer).
            - 2 to 4 multiple-choice quiz questions, each with 1 correctAnswer and 3 plausible wrongAnswers.
            Avoid repeating verbatim trivial headers and keep answers concise (under 20 words when possible).

            Note content:
            $clippedContent
        """.trimIndent()

        return try {
            val response = withTimeout(60_000L) {
                FirebaseAppCheck.getInstance(firebaseApp).getAppCheckToken(false).await()
                model.generateContent(prompt)
            }
            val rawJson = response.text
                ?: throw IllegalStateException("Gemini returned an empty response.")
            val parsed = json.decodeFromString<GeneratedStudyBatch>(rawJson)
            Result.success(parsed)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI study generation timed out", e)
            Result.failure(Exception("Generation timed out after 60 seconds. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Firebase AI study generation failed", e)
            val realMessage = buildString {
                val primary = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: e::class.java.simpleName
                append(primary)
                val causeMsg = e.cause?.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.cause?.message?.takeIf { it.isNotBlank() }
                if (!causeMsg.isNullOrBlank() && !primary.contains(causeMsg)) {
                    append(" (").append(causeMsg).append(")")
                }
            }
            Result.failure(Exception(realMessage, e))
        }
    }
}
