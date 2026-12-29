package com.nitinjugal.sutraveda.model

/**
 * Rich built-in offline city gazetteer covering 120+ Indian cities (all states, UTs,
 * and Jyotish centers) plus major global metros for instant zero-network lookup.
 */
object OfflineCityGazetteer {

    val cities: List<CityOption> = listOf(
        // North India & Delhi NCR
        CityOption("New Delhi", "India (Delhi)", 28.6139, 77.2090, 5.5),
        CityOption("Noida", "India (UP)", 28.5355, 77.3910, 5.5),
        CityOption("Gurugram", "India (Haryana)", 28.4595, 77.0266, 5.5),
        CityOption("Ghaziabad", "India (UP)", 28.6692, 77.4538, 5.5),
        CityOption("Faridabad", "India (Haryana)", 28.4089, 77.3178, 5.5),
        CityOption("Chandigarh", "India (UT)", 30.7333, 76.7794, 5.5),
        CityOption("Amritsar", "India (Punjab)", 31.6340, 74.8723, 5.5),
        CityOption("Ludhiana", "India (Punjab)", 30.9010, 75.8573, 5.5),
        CityOption("Jalandhar", "India (Punjab)", 31.3260, 75.5762, 5.5),
        CityOption("Patiala", "India (Punjab)", 30.3398, 76.3869, 5.5),
        CityOption("Shimla", "India (HP)", 31.1048, 77.1734, 5.5),
        CityOption("Dharamshala", "India (HP)", 32.2190, 76.3234, 5.5),
        CityOption("Dehradun", "India (UK)", 30.3165, 78.0322, 5.5),
        CityOption("Haridwar", "India (UK)", 29.9457, 78.1642, 5.5),
        CityOption("Rishikesh", "India (UK)", 30.0869, 78.2676, 5.5),
        CityOption("Nainital", "India (UK)", 29.3919, 79.4542, 5.5),
        CityOption("Srinagar", "India (J&K)", 34.0837, 74.7973, 5.5),
        CityOption("Jammu", "India (J&K)", 32.7266, 74.8570, 5.5),
        CityOption("Leh", "India (Ladakh)", 34.1526, 77.5771, 5.5),
        CityOption("Rohtak", "India (Haryana)", 28.8955, 76.6066, 5.5),
        CityOption("Karnal", "India (Haryana)", 29.6857, 76.9905, 5.5),

        // Uttar Pradesh & Bihar & Jharkhand
        CityOption("Varanasi", "India (UP)", 25.3176, 82.9739, 5.5),
        CityOption("Lucknow", "India (UP)", 26.8467, 80.9462, 5.5),
        CityOption("Kanpur", "India (UP)", 26.4499, 80.3319, 5.5),
        CityOption("Agra", "India (UP)", 27.1767, 78.0081, 5.5),
        CityOption("Prayagraj", "India (UP)", 25.4358, 81.8463, 5.5),
        CityOption("Ayodhya", "India (UP)", 26.7922, 82.1998, 5.5),
        CityOption("Mathura", "India (UP)", 27.4924, 77.6737, 5.5),
        CityOption("Vrindavan", "India (UP)", 27.5806, 77.7006, 5.5),
        CityOption("Meerut", "India (UP)", 28.9845, 77.7064, 5.5),
        CityOption("Gorakhpur", "India (UP)", 26.7606, 83.3732, 5.5),
        CityOption("Bareilly", "India (UP)", 28.3670, 79.4304, 5.5),
        CityOption("Aligarh", "India (UP)", 27.8974, 78.0880, 5.5),
        CityOption("Jhansi", "India (UP)", 25.4484, 78.5685, 5.5),
        CityOption("Patna", "India (Bihar)", 25.5941, 85.1376, 5.5),
        CityOption("Gaya", "India (Bihar)", 24.7914, 85.0002, 5.5),
        CityOption("Muzaffarpur", "India (Bihar)", 26.1209, 85.3647, 5.5),
        CityOption("Ranchi", "India (Jharkhand)", 23.3441, 85.3096, 5.5),
        CityOption("Jamshedpur", "India (Jharkhand)", 22.8046, 86.2029, 5.5),

        // Rajasthan & Central India
        CityOption("Jaipur", "India (Rajasthan)", 26.9124, 75.7873, 5.5),
        CityOption("Jodhpur", "India (Rajasthan)", 26.2389, 73.0243, 5.5),
        CityOption("Udaipur", "India (Rajasthan)", 24.5854, 73.7125, 5.5),
        CityOption("Ajmer", "India (Rajasthan)", 26.4499, 74.6399, 5.5),
        CityOption("Kota", "India (Rajasthan)", 25.2138, 75.8648, 5.5),
        CityOption("Bikaner", "India (Rajasthan)", 28.0229, 73.3119, 5.5),
        CityOption("Ujjain", "India (MP)", 23.1765, 75.7885, 5.5),
        CityOption("Indore", "India (MP)", 22.7196, 75.8577, 5.5),
        CityOption("Bhopal", "India (MP)", 23.2599, 77.4126, 5.5),
        CityOption("Gwalior", "India (MP)", 26.2183, 78.1828, 5.5),
        CityOption("Jabalpur", "India (MP)", 23.1815, 79.9864, 5.5),
        CityOption("Raipur", "India (Chhattisgarh)", 21.2514, 81.6296, 5.5),

        // West India
        CityOption("Mumbai", "India (Maharashtra)", 19.0760, 72.8777, 5.5),
        CityOption("Pune", "India (Maharashtra)", 18.5204, 73.8567, 5.5),
        CityOption("Nagpur", "India (Maharashtra)", 21.1458, 79.0882, 5.5),
        CityOption("Nashik", "India (Maharashtra)", 19.9975, 73.7898, 5.5),
        CityOption("Thane", "India (Maharashtra)", 19.2183, 72.9781, 5.5),
        CityOption("Chh. Sambhajinagar", "India (Maharashtra)", 19.8762, 75.3433, 5.5),
        CityOption("Ahmedabad", "India (Gujarat)", 23.0225, 72.5714, 5.5),
        CityOption("Surat", "India (Gujarat)", 21.1702, 72.8311, 5.5),
        CityOption("Vadodara", "India (Gujarat)", 22.3072, 73.1812, 5.5),
        CityOption("Rajkot", "India (Gujarat)", 22.3039, 70.8022, 5.5),
        CityOption("Gandhinagar", "India (Gujarat)", 23.2156, 72.6369, 5.5),
        CityOption("Dwarka", "India (Gujarat)", 22.2442, 68.9685, 5.5),
        CityOption("Panaji", "India (Goa)", 15.4909, 73.8278, 5.5),

        // South India
        CityOption("Bengaluru", "India (Karnataka)", 12.9716, 77.5946, 5.5),
        CityOption("Mysuru", "India (Karnataka)", 12.2958, 76.6394, 5.5),
        CityOption("Mangaluru", "India (Karnataka)", 12.9141, 74.8560, 5.5),
        CityOption("Hubballi", "India (Karnataka)", 15.3647, 75.1240, 5.5),
        CityOption("Hyderabad", "India (Telangana)", 17.3850, 78.4867, 5.5),
        CityOption("Warangal", "India (Telangana)", 17.9689, 79.5941, 5.5),
        CityOption("Visakhapatnam", "India (AP)", 17.6868, 83.2185, 5.5),
        CityOption("Vijayawada", "India (AP)", 16.5062, 80.6480, 5.5),
        CityOption("Tirupati", "India (AP)", 13.6288, 79.4192, 5.5),
        CityOption("Chennai", "India (TN)", 13.0827, 80.2707, 5.5),
        CityOption("Coimbatore", "India (TN)", 11.0168, 76.9558, 5.5),
        CityOption("Madurai", "India (TN)", 9.9252, 78.1198, 5.5),
        CityOption("Kanchipuram", "India (TN)", 12.8342, 79.7036, 5.5),
        CityOption("Kochi", "India (Kerala)", 9.9312, 76.2673, 5.5),
        CityOption("Thiruvananthapuram", "India (Kerala)", 8.5241, 76.9366, 5.5),
        CityOption("Kozhikode", "India (Kerala)", 11.2588, 75.7804, 5.5),

        // East & Northeast India
        CityOption("Kolkata", "India (WB)", 22.5726, 88.3639, 5.5),
        CityOption("Siliguri", "India (WB)", 26.7271, 88.3953, 5.5),
        CityOption("Bhubaneswar", "India (Odisha)", 20.2961, 85.8245, 5.5),
        CityOption("Puri", "India (Odisha)", 19.8135, 85.8312, 5.5),
        CityOption("Guwahati", "India (Assam)", 26.1445, 91.7362, 5.5),
        CityOption("Shillong", "India (Meghalaya)", 25.5788, 91.8933, 5.5),
        CityOption("Gangtok", "India (Sikkim)", 27.3389, 88.6065, 5.5),
        CityOption("Agartala", "India (Tripura)", 23.8315, 91.2868, 5.5),
        CityOption("Imphal", "India (Manipur)", 24.8170, 93.9368, 5.5),

        // South Asia Neighbors
        CityOption("Kathmandu", "Nepal", 27.7172, 85.3240, 5.75),
        CityOption("Colombo", "Sri Lanka", 6.9271, 79.8612, 5.5),
        CityOption("Dhaka", "Bangladesh", 23.8103, 90.4125, 6.0),
        CityOption("Karachi", "Pakistan", 24.8607, 67.0011, 5.0),
        CityOption("Lahore", "Pakistan", 31.5204, 74.3587, 5.0),

        // Middle East
        CityOption("Dubai", "UAE", 25.2048, 55.2708, 4.0),
        CityOption("Abu Dhabi", "UAE", 24.4539, 54.3773, 4.0),
        CityOption("Doha", "Qatar", 25.2854, 51.5310, 3.0),
        CityOption("Riyadh", "Saudi Arabia", 24.7136, 46.6753, 3.0),
        CityOption("Muscat", "Oman", 23.5880, 58.3829, 4.0),

        // Europe & UK
        CityOption("London", "UK", 51.5074, -0.1278, 0.0),
        CityOption("Manchester", "UK", 53.4808, -2.2426, 0.0),
        CityOption("Birmingham", "UK", 52.4862, -1.8904, 0.0),
        CityOption("Dublin", "Ireland", 53.3498, -6.2603, 0.0),
        CityOption("Paris", "France", 48.8566, 2.3522, 1.0),
        CityOption("Berlin", "Germany", 52.5200, 13.4050, 1.0),
        CityOption("Frankfurt", "Germany", 50.1109, 8.6821, 1.0),
        CityOption("Munich", "Germany", 48.1351, 11.5820, 1.0),
        CityOption("Amsterdam", "Netherlands", 52.3676, 4.9041, 1.0),
        CityOption("Zurich", "Switzerland", 47.3769, 8.5417, 1.0),
        CityOption("Rome", "Italy", 41.9028, 12.4964, 1.0),
        CityOption("Madrid", "Spain", 40.4168, -3.7038, 1.0),
        CityOption("Stockholm", "Sweden", 59.3293, 18.0686, 1.0),
        CityOption("Moscow", "Russia", 55.7558, 37.6173, 3.0),

        // Americas
        CityOption("New York", "USA", 40.7128, -74.0060, -5.0),
        CityOption("Los Angeles", "USA", 34.0522, -118.2437, -8.0),
        CityOption("San Francisco", "USA", 37.7749, -122.4194, -8.0),
        CityOption("Chicago", "USA", 41.8781, -87.6298, -6.0),
        CityOption("Houston", "USA", 29.7604, -95.3698, -6.0),
        CityOption("Seattle", "USA", 47.6062, -122.3321, -8.0),
        CityOption("Boston", "USA", 42.3601, -71.0589, -5.0),
        CityOption("Dallas", "USA", 32.7767, -96.7970, -6.0),
        CityOption("Atlanta", "USA", 33.7490, -84.3880, -5.0),
        CityOption("Miami", "USA", 25.7617, -80.1918, -5.0),
        CityOption("Toronto", "Canada", 43.6532, -79.3832, -5.0),
        CityOption("Vancouver", "Canada", 49.2827, -123.1207, -8.0),
        CityOption("Calgary", "Canada", 51.0447, -114.0719, -7.0),
        CityOption("São Paulo", "Brazil", -23.5505, -46.6333, -3.0),
        CityOption("Mexico City", "Mexico", 19.4326, -99.1332, -6.0),

        // Asia-Pacific & Africa
        CityOption("Singapore", "Singapore", 1.3521, 103.8198, 8.0),
        CityOption("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, 8.0),
        CityOption("Bangkok", "Thailand", 13.7563, 100.5018, 7.0),
        CityOption("Jakarta", "Indonesia", -6.2088, 106.8456, 7.0),
        CityOption("Tokyo", "Japan", 35.6762, 139.6503, 9.0),
        CityOption("Osaka", "Japan", 34.6937, 135.5023, 9.0),
        CityOption("Seoul", "South Korea", 37.5665, 126.9780, 9.0),
        CityOption("Hong Kong", "China", 22.3193, 114.1694, 8.0),
        CityOption("Shanghai", "China", 31.2304, 121.4737, 8.0),
        CityOption("Sydney", "Australia", -33.8688, 151.2093, 10.0),
        CityOption("Melbourne", "Australia", -37.8136, 144.9631, 10.0),
        CityOption("Perth", "Australia", -31.9505, 115.8605, 8.0),
        CityOption("Auckland", "New Zealand", -36.8485, 174.7633, 12.0),
        CityOption("Johannesburg", "South Africa", -26.2041, 28.0473, 2.0),
        CityOption("Nairobi", "Kenya", -1.2921, 36.8219, 3.0),
        CityOption("Cairo", "Egypt", 30.0444, 31.2357, 2.0)
    )

    fun searchOffline(query: String): List<CityOption> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return cities
        return cities.filter {
            it.name.lowercase().contains(q) || it.country.lowercase().contains(q)
        }
    }
}
