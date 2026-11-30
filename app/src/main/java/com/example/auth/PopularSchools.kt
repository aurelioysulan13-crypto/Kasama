package com.example.auth

data class SchoolOption(
    val name: String,
    val subtitle: String
)

object PopularSchools {
    val list: List<SchoolOption> = listOf(
        SchoolOption("University of the Philippines Diliman", "Quezon City • State University"),
        SchoolOption("Ateneo de Manila University", "Quezon City • Private University"),
        SchoolOption("De La Salle University", "Manila • Private University"),
        SchoolOption("University of Santo Tomas", "Manila • Private University"),
        SchoolOption("Polytechnic University of the Philippines", "Manila • State University"),
        SchoolOption("Far Eastern University", "Manila • Private University"),
        SchoolOption("Mapúa University", "Manila • Engineering & Tech"),
        SchoolOption("Adamson University", "Manila • Private University"),
        SchoolOption("Philippine Science High School", "National • Science High School"),
        SchoolOption("University of the East", "Manila • Private University"),
        SchoolOption("Pamantasan ng Lungsod ng Maynila", "Manila • City University"),
        SchoolOption("University of San Carlos", "Cebu City • Private University"),
        SchoolOption("Silliman University", "Dumaguete • Private University"),
        SchoolOption("Xavier University – Ateneo de Cagayan", "Cagayan de Oro • Private University"),
        SchoolOption("Ateneo de Davao University", "Davao City • Private University"),
        SchoolOption("Mindanao State University – IIT", "Iligan City • State University"),
        SchoolOption("Saint Louis University", "Baguio City • Private University"),
        SchoolOption("University of the Philippines Manila", "Manila • State University"),
        SchoolOption("University of the Philippines Los Baños", "Laguna • State University"),
        SchoolOption("Technological University of the Philippines", "Manila • State University")
    )
}
