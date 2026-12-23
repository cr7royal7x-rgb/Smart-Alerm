package com.example.data.local

data class WorldCityOption(
    val cityName: String,
    val countryName: String,
    val zoneId: String
)

object WorldCitiesCatalog {
    val cities: List<WorldCityOption> = listOf(
        WorldCityOption("New York", "United States", "America/New_York"),
        WorldCityOption("Los Angeles", "United States", "America/Los_Angeles"),
        WorldCityOption("Chicago", "United States", "America/Chicago"),
        WorldCityOption("Denver", "United States", "America/Denver"),
        WorldCityOption("Toronto", "Canada", "America/Toronto"),
        WorldCityOption("Vancouver", "Canada", "America/Vancouver"),
        WorldCityOption("Mexico City", "Mexico", "America/Mexico_City"),
        WorldCityOption("São Paulo", "Brazil", "America/Sao_Paulo"),
        WorldCityOption("Buenos Aires", "Argentina", "America/Argentina/Buenos_Aires"),
        WorldCityOption("London", "United Kingdom", "Europe/London"),
        WorldCityOption("Dublin", "Ireland", "Europe/Dublin"),
        WorldCityOption("Paris", "France", "Europe/Paris"),
        WorldCityOption("Berlin", "Germany", "Europe/Berlin"),
        WorldCityOption("Madrid", "Spain", "Europe/Madrid"),
        WorldCityOption("Rome", "Italy", "Europe/Rome"),
        WorldCityOption("Amsterdam", "Netherlands", "Europe/Amsterdam"),
        WorldCityOption("Zurich", "Switzerland", "Europe/Zurich"),
        WorldCityOption("Stockholm", "Sweden", "Europe/Stockholm"),
        WorldCityOption("Athens", "Greece", "Europe/Athens"),
        WorldCityOption("Istanbul", "Turkey", "Europe/Istanbul"),
        WorldCityOption("Cairo", "Egypt", "Africa/Cairo"),
        WorldCityOption("Lagos", "Nigeria", "Africa/Lagos"),
        WorldCityOption("Nairobi", "Kenya", "Africa/Nairobi"),
        WorldCityOption("Johannesburg", "South Africa", "Africa/Johannesburg"),
        WorldCityOption("Dubai", "UAE", "Asia/Dubai"),
        WorldCityOption("Riyadh", "Saudi Arabia", "Asia/Riyadh"),
        WorldCityOption("Karachi", "Pakistan", "Asia/Karachi"),
        WorldCityOption("Mumbai", "India", "Asia/Kolkata"),
        WorldCityOption("New Delhi", "India", "Asia/Kolkata"),
        WorldCityOption("Dhaka", "Bangladesh", "Asia/Dhaka"),
        WorldCityOption("Bangkok", "Thailand", "Asia/Bangkok"),
        WorldCityOption("Jakarta", "Indonesia", "Asia/Jakarta"),
        WorldCityOption("Singapore", "Singapore", "Asia/Singapore"),
        WorldCityOption("Kuala Lumpur", "Malaysia", "Asia/Kuala_Lumpur"),
        WorldCityOption("Hong Kong", "China", "Asia/Hong_Kong"),
        WorldCityOption("Beijing", "China", "Asia/Shanghai"),
        WorldCityOption("Taipei", "Taiwan", "Asia/Taipei"),
        WorldCityOption("Seoul", "South Korea", "Asia/Seoul"),
        WorldCityOption("Tokyo", "Japan", "Asia/Tokyo"),
        WorldCityOption("Sydney", "Australia", "Australia/Sydney"),
        WorldCityOption("Melbourne", "Australia", "Australia/Melbourne"),
        WorldCityOption("Perth", "Australia", "Australia/Perth"),
        WorldCityOption("Auckland", "New Zealand", "Pacific/Auckland"),
        WorldCityOption("Honolulu", "United States", "Pacific/Honolulu")
    )
}
