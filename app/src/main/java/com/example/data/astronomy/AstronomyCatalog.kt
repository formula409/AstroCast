package com.example.data.astronomy

import androidx.compose.ui.graphics.Color
import com.example.data.model.CelestialCategory
import com.example.data.model.CelestialObject
import com.example.data.model.ConstellationSegment
import com.example.data.model.ObservingLocation

object AstronomyCatalog {

    private val BlueWhite = Color(0xFFAAD4FF)
    private val PureWhite = Color(0xFFF5F8FF)
    private val WarmWhite = Color(0xFFFFF1D6)
    private val GoldYellow = Color(0xFFFFD875)
    private val OrangeGiant = Color(0xFFFFA559)
    private val RedSupergiant = Color(0xFFFF6B57)
    private val NebulaGlow = Color(0xFF5CE1E6)
    private val GalaxyGlow = Color(0xFFB794F6)

    val presetLocations: List<ObservingLocation> = listOf(
        ObservingLocation("Joshua Tree Dark Sky", "California, USA", 33.8734, -115.9010, bortleEstimate = 2),
        ObservingLocation("Mauna Kea Observatory", "Hawaii, USA", 19.8207, -155.4681, bortleEstimate = 1),
        ObservingLocation("Cherry Springs Park", "Pennsylvania, USA", 41.6626, -77.8231, bortleEstimate = 2),
        ObservingLocation("Atacama Desert (ALMA)", "Antofagasta, Chile", -23.0234, -67.7538, bortleEstimate = 1),
        ObservingLocation("Bryce Canyon Reserve", "Utah, USA", 37.5930, -112.1871, bortleEstimate = 2),
        ObservingLocation("La Palma Roque", "Canary Islands, Spain", 28.7636, -17.8947, bortleEstimate = 1),
        ObservingLocation("Aoraki Mt. John", "Canterbury, New Zealand", -43.9854, 170.4649, bortleEstimate = 1),
        ObservingLocation("San Francisco Bay", "California, USA", 37.7749, -122.4194, bortleEstimate = 7),
        ObservingLocation("London Greenwich", "United Kingdom", 51.4769, -0.0005, bortleEstimate = 8),
        ObservingLocation("Tokyo Skytree", "Japan", 35.6762, 139.6503, bortleEstimate = 9)
    )

    val brightStars: List<CelestialObject> = listOf(
        // Orion
        CelestialObject("betelgeuse", "Betelgeuse", "Alpha Ori", CelestialCategory.STAR, "Orion", 5.9195, 7.4071, 0.42, "548 ly", "Naked eye", "Red supergiant marking Orion's eastern shoulder.", RedSupergiant),
        CelestialObject("rigel", "Rigel", "Beta Ori", CelestialCategory.STAR, "Orion", 5.2423, -8.2016, 0.13, "863 ly", "Naked eye", "Brilliant blue-white supergiant at Orion's foot.", BlueWhite),
        CelestialObject("bellatrix", "Bellatrix", "Gamma Ori", CelestialCategory.STAR, "Orion", 5.4189, 6.3497, 1.64, "250 ly", "Naked eye", "Blue giant forming Orion's western shoulder.", BlueWhite),
        CelestialObject("alnilam", "Alnilam", "Epsilon Ori", CelestialCategory.STAR, "Orion", 5.6036, -1.2019, 1.69, "2,000 ly", "Naked eye", "Center jewel of Orion's Belt, luminous blue supergiant.", BlueWhite),
        CelestialObject("alnitak", "Alnitak", "Zeta Ori", CelestialCategory.STAR, "Orion", 5.6793, -1.9426, 1.77, "1,260 ly", "Naked eye / Binoculars", "Eastern Belt star near the Flame and Horsehead Nebulae.", BlueWhite),
        CelestialObject("mintaka", "Mintaka", "Delta Ori", CelestialCategory.STAR, "Orion", 5.5334, -0.2991, 2.23, "1,200 ly", "Naked eye", "Western Belt star straddling the celestial equator.", BlueWhite),
        CelestialObject("saiph", "Saiph", "Kappa Ori", CelestialCategory.STAR, "Orion", 5.7959, -9.6696, 2.09, "650 ly", "Naked eye", "Blue supergiant marking Orion's southeastern knee.", BlueWhite),

        // Canis Major & Winter Hexagon
        CelestialObject("sirius", "Sirius", "Alpha CMa", CelestialCategory.STAR, "Canis Major", 6.7525, -16.7161, -1.46, "8.6 ly", "Naked eye", "Brightest star in Earth's night sky, intensely blue-white.", BlueWhite),
        CelestialObject("adhara", "Adhara", "Epsilon CMa", CelestialCategory.STAR, "Canis Major", 6.9771, -28.9721, 1.50, "430 ly", "Naked eye", "Bright binary star in the southern flank of Canis Major.", BlueWhite),
        CelestialObject("mirzam", "Mirzam", "Beta CMa", CelestialCategory.STAR, "Canis Major", 6.3783, -17.9559, 1.98, "500 ly", "Naked eye", "The 'Announcer' rising just ahead of Sirius.", BlueWhite),
        CelestialObject("procyon", "Procyon", "Alpha CMi", CelestialCategory.STAR, "Canis Minor", 7.6550, 5.2250, 0.34, "11.5 ly", "Naked eye", "Nearby warm-white star anchoring the Winter Triangle.", WarmWhite),
        CelestialObject("aldebaran", "Aldebaran", "Alpha Tau", CelestialCategory.STAR, "Taurus", 4.5987, 16.5093, 0.86, "65 ly", "Naked eye / Binoculars", "Fiery orange giant glaring as the Bull's Eye beside the Hyades.", OrangeGiant),
        CelestialObject("elnath", "Elnath", "Beta Tau", CelestialCategory.STAR, "Taurus", 5.4382, 28.6074, 1.65, "134 ly", "Naked eye", "Northern horn tip of Taurus bordering Auriga.", BlueWhite),
        CelestialObject("capella", "Capella", "Alpha Aur", CelestialCategory.STAR, "Auriga", 5.2782, 45.9980, 0.08, "42.9 ly", "Naked eye", "Golden quadruple star system riding high overhead in winter.", GoldYellow),
        CelestialObject("pollux", "Pollux", "Beta Gem", CelestialCategory.STAR, "Gemini", 7.7553, 28.0262, 1.14, "33.8 ly", "Naked eye", "Orange giant hosting a confirmed exoplanet.", OrangeGiant),
        CelestialObject("castor", "Castor", "Alpha Gem", CelestialCategory.STAR, "Gemini", 7.5767, 31.8883, 1.58, "51 ly", "Small telescope", "Sextuple star system easily split into gleaming twins.", PureWhite),

        // Circumpolar North: Ursa Major, Cassiopeia, Polaris
        CelestialObject("polaris", "Polaris", "Alpha UMi", CelestialCategory.STAR, "Ursa Minor", 2.5303, 89.2641, 1.98, "433 ly", "Naked eye", "The North Star, anchor of celestial navigation.", GoldYellow),
        CelestialObject("dubhe", "Dubhe", "Alpha UMa", CelestialCategory.STAR, "Ursa Major", 11.0621, 61.7510, 1.79, "123 ly", "Naked eye", "Northern pointer star of the Big Dipper bowl.", GoldYellow),
        CelestialObject("merak", "Merak", "Beta UMa", CelestialCategory.STAR, "Ursa Major", 11.0307, 56.3824, 2.37, "79.7 ly", "Naked eye", "Southern pointer star leading straight to Polaris.", PureWhite),
        CelestialObject("phecda", "Phecda", "Gamma UMa", CelestialCategory.STAR, "Ursa Major", 11.8972, 53.6948, 2.44, "83.2 ly", "Naked eye", "Lower-left bowl star of the Big Dipper.", PureWhite),
        CelestialObject("megrez", "Megrez", "Delta UMa", CelestialCategory.STAR, "Ursa Major", 12.2570, 57.0326, 3.31, "80.5 ly", "Naked eye", "Junction connecting the Dipper's bowl and handle.", PureWhite),
        CelestialObject("alioth", "Alioth", "Epsilon UMa", CelestialCategory.STAR, "Ursa Major", 12.9005, 55.9598, 1.77, "82.6 ly", "Naked eye", "Brightest star in Ursa Major along the Dipper handle.", PureWhite),
        CelestialObject("mizar", "Mizar & Alcor", "Zeta UMa", CelestialCategory.STAR, "Ursa Major", 13.3988, 54.9254, 2.23, "82.8 ly", "Naked eye / Binoculars", "Classic naked-eye visual double star in the Dipper handle.", PureWhite),
        CelestialObject("alkaid", "Alkaid", "Eta UMa", CelestialCategory.STAR, "Ursa Major", 13.7923, 49.3133, 1.86, "104 ly", "Naked eye", "Blue-white tip of the Big Dipper handle.", BlueWhite),

        // Cassiopeia
        CelestialObject("caph", "Caph", "Beta Cas", CelestialCategory.STAR, "Cassiopeia", 0.1529, 59.1498, 2.27, "54.7 ly", "Naked eye", "Westernmost star of Cassiopeia's W asterism.", WarmWhite),
        CelestialObject("schedar", "Schedar", "Alpha Cas", CelestialCategory.STAR, "Cassiopeia", 0.6751, 56.5373, 2.23, "228 ly", "Naked eye", "Warm orange giant anchoring Cassiopeia.", OrangeGiant),
        CelestialObject("gamma_cas", "Gamma Cas", "Gamma Cas", CelestialCategory.STAR, "Cassiopeia", 0.9451, 60.7167, 2.15, "550 ly", "Naked eye", "Rapidly spinning variable blue star at the center of the W.", BlueWhite),
        CelestialObject("ruchbah", "Ruchbah", "Delta Cas", CelestialCategory.STAR, "Cassiopeia", 1.4303, 60.2353, 2.68, "99.4 ly", "Naked eye", "Eclipsing binary guiding toward the Double Cluster.", PureWhite),
        CelestialObject("segin", "Segin", "Epsilon Cas", CelestialCategory.STAR, "Cassiopeia", 1.9066, 63.6701, 3.38, "440 ly", "Naked eye", "Eastern end of Cassiopeia's luminous W.", BlueWhite),

        // Summer Triangle & Autumn/Spring Giants
        CelestialObject("vega", "Vega", "Alpha Lyr", CelestialCategory.STAR, "Lyra", 18.6156, 38.7837, 0.03, "25.0 ly", "Naked eye", "Sapphire-white beacon crowning the Summer Triangle.", BlueWhite),
        CelestialObject("deneb", "Deneb", "Alpha Cyg", CelestialCategory.STAR, "Cygnus", 20.6905, 45.2803, 1.25, "2,600 ly", "Naked eye", "Immense supergiant at the tail of the Swan in the Milky Way.", PureWhite),
        CelestialObject("sadr", "Sadr", "Gamma Cyg", CelestialCategory.STAR, "Cygnus", 20.3705, 40.2567, 2.23, "1,800 ly", "Binoculars", "Heart of the Northern Cross framed by rich Milky Way dust.", GoldYellow),
        CelestialObject("albireo", "Albireo", "Beta Cyg", CelestialCategory.STAR, "Cygnus", 19.5120, 27.9597, 3.05, "430 ly", "Small telescope", "Famous sapphire-and-gold double star at Cygnus's beak.", GoldYellow),
        CelestialObject("altair", "Altair", "Alpha Aql", CelestialCategory.STAR, "Aquila", 19.8464, 8.8683, 0.76, "16.7 ly", "Naked eye", "Rapidly rotating nearby star completing the Summer Triangle.", PureWhite),
        CelestialObject("arcturus", "Arcturus", "Alpha Boo", CelestialCategory.STAR, "Bootes", 14.2610, 19.1824, -0.05, "36.7 ly", "Naked eye", "Brightest northern hemisphere star, a glowing golden-orange giant.", OrangeGiant),
        CelestialObject("spica", "Spica", "Alpha Vir", CelestialCategory.STAR, "Virgo", 13.4199, -11.1613, 0.97, "250 ly", "Naked eye", "Close blue binary blazing near the ecliptic.", BlueWhite),
        CelestialObject("regulus", "Regulus", "Alpha Leo", CelestialCategory.STAR, "Leo", 10.1395, 11.9672, 1.35, "79.3 ly", "Naked eye", "Heart of the Lion at the base of the Sickle asterism.", BlueWhite),
        CelestialObject("denebola", "Denebola", "Beta Leo", CelestialCategory.STAR, "Leo", 11.8177, 14.5721, 2.14, "35.9 ly", "Naked eye", "Bright white star marking Leo's tail.", PureWhite),
        CelestialObject("antares", "Antares", "Alpha Sco", CelestialCategory.STAR, "Scorpius", 16.4901, -26.4320, 0.96, "550 ly", "Naked eye", "Crimson supergiant 'Rival of Mars' in the heart of Scorpius.", RedSupergiant),
        CelestialObject("fomalhaut", "Fomalhaut", "Alpha PsA", CelestialCategory.STAR, "Piscis Austrinus", 22.9608, -29.6222, 1.16, "25.1 ly", "Naked eye", "Lonely autumn beacon surrounded by a vast debris disk.", PureWhite),
        CelestialObject("mirfak", "Mirfak", "Alpha Per", CelestialCategory.STAR, "Perseus", 3.4054, 49.8612, 1.79, "510 ly", "Binoculars", "Yellow supergiant embedded in the Alpha Persei cluster.", WarmWhite),
        CelestialObject("algol", "Algol", "Beta Per", CelestialCategory.STAR, "Perseus", 3.1361, 40.9556, 2.12, "90 ly", "Naked eye", "Famous eclipsing binary dimming visibly every 2.87 days.", BlueWhite),
        CelestialObject("canopus", "Canopus", "Alpha Car", CelestialCategory.STAR, "Carina", 6.3992, -52.6957, -0.74, "310 ly", "Naked eye", "Second brightest star in the sky, dominant in southern latitudes.", WarmWhite),
        CelestialObject("achernar", "Achernar", "Alpha Eri", CelestialCategory.STAR, "Eridanus", 1.6286, -57.2367, 0.46, "139 ly", "Naked eye", "Southern end of the celestial river Eridanus.", BlueWhite)
    )

    val nebulae: List<CelestialObject> = listOf(
        CelestialObject("m42", "Orion Nebula", "M42 / NGC 1976", CelestialCategory.NEBULA, "Orion", 5.5881, -5.3911, 4.0, "1,344 ly", "Naked eye / Binoculars", "Spectacular stellar nursery visible as a misty jewel in Orion's sword.", NebulaGlow),
        CelestialObject("m8", "Lagoon Nebula", "M8 / NGC 6523", CelestialCategory.NEBULA, "Sagittarius", 18.0600, -24.3867, 6.0, "4,100 ly", "Binoculars / Scope", "Vast glowing interstellar cloud bisected by a dark dust lane.", NebulaGlow),
        CelestialObject("m57", "Ring Nebula", "M57 / NGC 6720", CelestialCategory.NEBULA, "Lyra", 18.8931, 33.0292, 8.8, "2,570 ly", "Telescope (4\"+)", "Iconic smoke-ring planetary nebula expelled by a dying sun-like star.", NebulaGlow),
        CelestialObject("m27", "Dumbbell Nebula", "M27 / NGC 6853", CelestialCategory.NEBULA, "Vulpecula", 19.9934, 22.7211, 7.5, "1,360 ly", "Binoculars / Scope", "Bright hourglass planetary nebula easy in small optics.", NebulaGlow),
        CelestialObject("m1", "Crab Nebula", "M1 / NGC 1952", CelestialCategory.NEBULA, "Taurus", 5.5755, 22.0145, 8.4, "6,500 ly", "Telescope (4\"+)", "Expanding supernova remnant recorded by astronomers in 1054 AD.", NebulaGlow),
        CelestialObject("ngc7000", "North America Nebula", "NGC 7000", CelestialCategory.NEBULA, "Cygnus", 20.9800, 44.3300, 4.0, "2,590 ly", "Wide binoculars / UHC", "Enormous emission nebula near Deneb shaped like North America.", NebulaGlow),
        CelestialObject("m20", "Trifid Nebula", "M20 / NGC 6514", CelestialCategory.NEBULA, "Sagittarius", 18.0433, -23.0300, 6.3, "4,100 ly", "Small telescope", "Three-lobed emission and blue reflection nebula near M8.", NebulaGlow),
        CelestialObject("m16", "Eagle Nebula", "M16 / NGC 6611", CelestialCategory.NEBULA, "Serpens", 18.3133, -13.7833, 6.0, "5,700 ly", "Telescope", "Home to the legendary Pillars of Creation star-forming spires.", NebulaGlow),
        CelestialObject("ngc2237", "Rosette Nebula", "NGC 2237", CelestialCategory.NEBULA, "Monoceros", 6.5333, 5.0500, 9.0, "5,200 ly", "Wide scope / Astro-cam", "Giant floral emission ring encircling an open star cluster.", NebulaGlow),
        CelestialObject("ngc7293", "Helix Nebula", "NGC 7293", CelestialCategory.NEBULA, "Aquarius", 22.4941, -20.8371, 7.6, "655 ly", "Binoculars (dark sky)", "One of the closest bright planetary nebulae, nicknamed the Eye of God.", NebulaGlow),
        CelestialObject("ngc6960", "Veil Nebula", "NGC 6960 / 6992", CelestialCategory.NEBULA, "Cygnus", 20.7611, 30.7167, 7.0, "2,400 ly", "Scope + OIII filter", "Delicate filamentary supernova loop stretching 3° across Cygnus.", NebulaGlow),
        CelestialObject("ngc3372", "Carina Nebula", "NGC 3372", CelestialCategory.NEBULA, "Carina", 10.7514, -59.8678, 1.0, "8,500 ly", "Naked eye (Southern)", "Immense southern emission complex brighter and larger than Orion.", NebulaGlow)
    )

    val galaxiesAndClusters: List<CelestialObject> = listOf(
        CelestialObject("m31", "Andromeda Galaxy", "M31 / NGC 224", CelestialCategory.GALAXY, "Andromeda", 0.7123, 41.2687, 3.4, "2.5M ly", "Naked eye / Binoculars", "Nearest major spiral galaxy, glowing softly even without optics.", GalaxyGlow),
        CelestialObject("m45", "Pleiades Cluster", "M45 · Seven Sisters", CelestialCategory.GALAXY, "Taurus", 3.7900, 24.1167, 1.6, "444 ly", "Naked eye / Binoculars", "Jewel-box open star cluster wrapped in delicate blue reflection wisps.", GalaxyGlow),
        CelestialObject("m33", "Triangulum Galaxy", "M33 / NGC 598", CelestialCategory.GALAXY, "Triangulum", 1.5641, 30.6599, 5.7, "2.7M ly", "Binoculars (dark sky)", "Face-on spiral neighbor rewarding crystal-clear low-haze nights.", GalaxyGlow),
        CelestialObject("m81", "Bode's Galaxy", "M81 / NGC 3031", CelestialCategory.GALAXY, "Ursa Major", 9.9259, 69.0653, 6.9, "11.8M ly", "Binoculars / Scope", "Grand-design spiral forming a classic telescopic pair with M82.", GalaxyGlow),
        CelestialObject("m82", "Cigar Galaxy", "M82 / NGC 3034", CelestialCategory.GALAXY, "Ursa Major", 9.9312, 69.6797, 8.4, "11.5M ly", "Small telescope", "Edge-on starburst galaxy glowing intensely right beside M81.", GalaxyGlow),
        CelestialObject("m51", "Whirlpool Galaxy", "M51 / NGC 5194", CelestialCategory.GALAXY, "Canes Venatici", 13.4980, 47.1953, 8.4, "23M ly", "Telescope (6\"+)", "Classic interacting spiral arms curling near the Big Dipper's tip.", GalaxyGlow),
        CelestialObject("m104", "Sombrero Galaxy", "M104 / NGC 4594", CelestialCategory.GALAXY, "Virgo", 12.6665, -11.6231, 8.0, "29M ly", "Small telescope", "Edge-on lenticular-spiral galaxy sliced by a dramatic equatorial dust lane.", GalaxyGlow),
        CelestialObject("m13", "Hercules Cluster", "M13 / NGC 6205", CelestialCategory.GALAXY, "Hercules", 16.6949, 36.4613, 5.8, "22,200 ly", "Binoculars / Scope", "Dazzling globular sphere of 300,000 ancient stars.", GalaxyGlow),
        CelestialObject("m44", "Beehive Cluster", "M44 · Praesepe", CelestialCategory.GALAXY, "Cancer", 8.6733, 19.6667, 3.7, "577 ly", "Naked eye / Binoculars", "Sparkling swarm of stars shining between Gemini and Leo.", GalaxyGlow),
        CelestialObject("ngc869", "Double Cluster", "NGC 869 & 884", CelestialCategory.GALAXY, "Perseus", 2.3333, 57.1333, 3.7, "7,500 ly", "Naked eye / Binoculars", "Twin jewel-like open star clusters framed between Perseus and Cassiopeia.", GalaxyGlow),
        CelestialObject("m101", "Pinwheel Galaxy", "M101 / NGC 5457", CelestialCategory.GALAXY, "Ursa Major", 14.0535, 54.3488, 7.9, "21M ly", "Telescope (dark sky)", "Sprawling face-on spiral demanding minimal haze and moonless darkness.", GalaxyGlow),
        CelestialObject("ngc5139", "Omega Centauri", "NGC 5139", CelestialCategory.GALAXY, "Centaurus", 13.4464, -47.4795, 3.9, "17,000 ly", "Naked eye (Southern)", "Milky Way's largest globular cluster containing 10 million stars.", GalaxyGlow)
    )

    val constellationLines: List<ConstellationSegment> = listOf(
        // Orion
        ConstellationSegment("Orion", "betelgeuse", "bellatrix"),
        ConstellationSegment("Orion", "bellatrix", "mintaka"),
        ConstellationSegment("Orion", "mintaka", "alnilam"),
        ConstellationSegment("Orion", "alnilam", "alnitak"),
        ConstellationSegment("Orion", "alnitak", "betelgeuse"),
        ConstellationSegment("Orion", "mintaka", "rigel"),
        ConstellationSegment("Orion", "alnitak", "saiph"),
        ConstellationSegment("Orion", "rigel", "saiph"),
        // Ursa Major (Big Dipper)
        ConstellationSegment("Ursa Major", "dubhe", "merak"),
        ConstellationSegment("Ursa Major", "merak", "phecda"),
        ConstellationSegment("Ursa Major", "phecda", "megrez"),
        ConstellationSegment("Ursa Major", "megrez", "dubhe"),
        ConstellationSegment("Ursa Major", "megrez", "alioth"),
        ConstellationSegment("Ursa Major", "alioth", "mizar"),
        ConstellationSegment("Ursa Major", "mizar", "alkaid"),
        // Cassiopeia
        ConstellationSegment("Cassiopeia", "caph", "schedar"),
        ConstellationSegment("Cassiopeia", "schedar", "gamma_cas"),
        ConstellationSegment("Cassiopeia", "gamma_cas", "ruchbah"),
        ConstellationSegment("Cassiopeia", "ruchbah", "segin"),
        // Canis Major
        ConstellationSegment("Canis Major", "mirzam", "sirius"),
        ConstellationSegment("Canis Major", "sirius", "adhara"),
        // Cygnus
        ConstellationSegment("Cygnus", "deneb", "sadr"),
        ConstellationSegment("Cygnus", "sadr", "albireo"),
        // Gemini
        ConstellationSegment("Gemini", "castor", "pollux"),
        // Taurus
        ConstellationSegment("Taurus", "aldebaran", "elnath"),
        // Perseus
        ConstellationSegment("Perseus", "mirfak", "algol"),
        // Leo
        ConstellationSegment("Leo", "regulus", "denebola")
    )
}
