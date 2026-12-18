package com.example.ui.dashboard

import androidx.compose.ui.graphics.Color
import com.example.data.CompanyProfile

enum class DashboardViewMode {
    CITY_MAP,
    HQ_COMPOUND,
}

enum class CityBuildingType {
    COMPANY_HQ,
    DEALERSHIP,
    TRAILER_MARKET,
    BID_HOUSE,
    BANK,
    GOVERNMENT,
    SPARE_PARTS,
    CITY_HALL,
    FUEL_DEPOT,
    FREIGHT_PORT,
}

enum class HqBuildingType {
    DISPATCH_OFFICE,
    HEAVY_GARAGE,
    SERVICE_WORKSHOP,
    FUEL_WASH_BAY,
    PARTS_WAREHOUSE,
    FREIGHT_DOCK,
}

data class CityBuilding(
    val type: CityBuildingType,
    val name: String,
    val district: String,
    val description: String,
    val mapX: Float,
    val mapY: Float,
    val pinColor: Color,
    val hasNotification: Boolean = false,
)

data class HqBuilding(
    val type: HqBuildingType,
    val name: String,
    val role: String,
    val description: String,
    val level: Int = 1,
    val normX: Float,
    val normY: Float,
    val normW: Float,
    val normH: Float,
    val accentColor: Color,
)

sealed interface SelectedStructure {
    data class City(val building: CityBuilding) : SelectedStructure
    data class Hq(val building: HqBuilding) : SelectedStructure
}

data class DashboardUiState(
    val company: CompanyProfile = CompanyProfile("Apex Logistics", "AL", 1, 50_000, 2),
    val viewMode: DashboardViewMode = DashboardViewMode.CITY_MAP,
    val cityBuildings: List<CityBuilding> = defaultCityBuildings(company.name),
    val hqBuildings: List<HqBuilding> = defaultHqBuildings(company.name),
    val selectedStructure: SelectedStructure? = null,
    val cameraResetTick: Int = 0,
)

fun defaultCityBuildings(companyName: String): List<CityBuilding> = listOf(
    CityBuilding(
        type = CityBuildingType.COMPANY_HQ,
        name = companyName,
        district = "Freight Terminal · West Gate",
        description = "Your trucking company headquarters and logistics compound. Enter to inspect your dispatch office, garage, workshop, fuel island, and parts warehouse.",
        mapX = 0.34f,
        mapY = 0.45f,
        pinColor = Color(0xFFE4B444),
        hasNotification = true,
    ),
    CityBuilding(
        type = CityBuildingType.GOVERNMENT,
        name = "Gov. Transport Dept",
        district = "North Civic Block",
        description = "Interstate DOT compliance, safety inspections, and federal highway freight contracts.",
        mapX = 0.64f,
        mapY = 0.28f,
        pinColor = Color(0xFF635BFF),
    ),
    CityBuilding(
        type = CityBuildingType.CITY_HALL,
        name = "City Hall",
        district = "Civic Square",
        description = "Municipal employment, staff recruitment, and local carrier operating permits.",
        mapX = 0.34f,
        mapY = 0.28f,
        pinColor = Color(0xFF3E68F4),
    ),
    CityBuilding(
        type = CityBuildingType.BANK,
        name = "Metro Bank",
        district = "Financial Plaza",
        description = "Fleet expansion loans, credit lines, and commercial carrier accounts.",
        mapX = 0.64f,
        mapY = 0.45f,
        pinColor = Color(0xFF17B26A),
    ),
    CityBuilding(
        type = CityBuildingType.DEALERSHIP,
        name = "Truck Dealership",
        district = "South Highway Row",
        description = "Factory-new Class 8 aero linehaul, cabover urban, and heavy mountain tractors.",
        mapX = 0.64f,
        mapY = 0.64f,
        pinColor = Color(0xFF00C8FF),
        hasNotification = true,
    ),
    CityBuilding(
        type = CityBuildingType.BID_HOUSE,
        name = "Bid House & Used Yard",
        district = "South Auction Lot",
        description = "Second-hand fleet auctions, repossessed tractors, and certified used heavy haulers.",
        mapX = 0.64f,
        mapY = 0.80f,
        pinColor = Color(0xFFE4B444),
        hasNotification = true,
    ),
    CityBuilding(
        type = CityBuildingType.TRAILER_MARKET,
        name = "Trailer Market",
        district = "East Freight Lot",
        description = "Separate commercial semi-trailer lot: dry vans, reefers, and hazmat tankers delivered to Company Storage.",
        mapX = 0.87f,
        mapY = 0.64f,
        pinColor = Color(0xFF8B7CFA),
        hasNotification = true,
    ),
    CityBuilding(
        type = CityBuildingType.SPARE_PARTS,
        name = "Spare Parts Dealer",
        district = "Industrial Auto Row",
        description = "Heavy-duty diesel turbos, steer/drive tires, air brakes, and suspension kits.",
        mapX = 0.34f,
        mapY = 0.64f,
        pinColor = Color(0xFFF79009),
    ),
    CityBuilding(
        type = CityBuildingType.FUEL_DEPOT,
        name = "Fuel Terminal",
        district = "East Interchange",
        description = "Wholesale diesel & 15W-40 engine oil terminal. Order bulk deliveries straight into your HQ Storage Tank.",
        mapX = 0.85f,
        mapY = 0.45f,
        pinColor = Color(0xFFEF6820),
        hasNotification = true,
    ),
    CityBuilding(
        type = CityBuildingType.FREIGHT_PORT,
        name = "Harbor Freight",
        district = "West Container Docks",
        description = "Deep-water container quay feeding long-haul interstate loads.",
        mapX = 0.14f,
        mapY = 0.45f,
        pinColor = Color(0xFF06AED4),
    ),
)

/**
 * Real-world trucking terminal compound layout:
 * - Dispatch Office positioned beside the main entry/exit gate & weighbridge (segregated car lot outside loop)
 * - Fuel & Wash Bay positioned along the entry/exit corridor for inbound/outbound fueling
 * - Heavy Garage & Fleet Bays positioned along the main rear apron
 * - Service Workshop in the service triangle adjacent to Fuel & Garage with OOS staging apron
 * - Parts Warehouse positioned off the west dock & service loop
 */
fun defaultHqBuildings(companyName: String): List<HqBuilding> = listOf(
    HqBuilding(
        type = HqBuildingType.DISPATCH_OFFICE,
        name = "$companyName Office",
        role = "Dispatch & Gatehouse",
        description = "Operational nerve center overlooking the main gate and weighbridge scale, managing BOLs, drivers, and freight dispatch.",
        normX = 0.13f,
        normY = 0.545f,
        normW = 0.24f,
        normH = 0.115f,
        accentColor = Color(0xFF00C8FF),
    ),
    HqBuilding(
        type = HqBuildingType.FUEL_WASH_BAY,
        name = "Fuel Tank & Bay",
        role = "Bulk Storage & Fuel Island",
        description = "On-site bulk diesel storage tank, 15W-40 oil drum reserve, dual fuel island lanes, and dynamic trip burn telemetry.",
        normX = 0.58f,
        normY = 0.550f,
        normW = 0.23f,
        normH = 0.110f,
        accentColor = Color(0xFF17B26A),
    ),
    HqBuilding(
        type = HqBuildingType.HEAVY_GARAGE,
        name = "Heavy Garage",
        role = "Tractor Bays & Coupling",
        description = "Inspect owned tractors, configure fleet policies, and pull trailers from Company Storage when ready to couple.",
        normX = 0.13f,
        normY = 0.220f,
        normW = 0.34f,
        normH = 0.130f,
        accentColor = Color(0xFFE4B444),
    ),
    HqBuilding(
        type = HqBuildingType.SERVICE_WORKSHOP,
        name = "Service Workshop",
        role = "Maintenance & Diagnostics",
        description = "Service triangle maintenance bays with heavy lifts, diagnostic pits, and out-of-service staging stalls.",
        normX = 0.54f,
        normY = 0.220f,
        normW = 0.27f,
        normH = 0.130f,
        accentColor = Color(0xFFF79009),
    ),
    HqBuilding(
        type = HqBuildingType.PARTS_WAREHOUSE,
        name = "Company Storage",
        role = "Trailer Yard & Spares",
        description = "Company trailer yard and depot storing unhitched trailers, cargo seals, and DOT inspection readiness.",
        normX = 0.13f,
        normY = 0.385f,
        normW = 0.22f,
        normH = 0.125f,
        accentColor = Color(0xFF6E5BF7),
    ),
    HqBuilding(
        type = HqBuildingType.FREIGHT_DOCK,
        name = "Freight Terminal Dock",
        role = "Regional LTL & Cross-Dock",
        description = "Less-Than-Truckload (LTL) loading dock for regional freight consolidation and city-to-city distribution.",
        normX = 0.40f,
        normY = 0.385f,
        normW = 0.41f,
        normH = 0.125f,
        accentColor = Color(0xFF8B7CFA),
    ),
)
