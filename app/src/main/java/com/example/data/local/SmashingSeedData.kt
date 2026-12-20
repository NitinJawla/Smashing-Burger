package com.example.data.local

/**
 * Real Smashing Burgers data extracted from the attached:
 * 1. Menu image (WhatsApp_Image_2026-12-20_at_15.44.52)
 * 2. Complete Burger Costing PDF (19 Dec 2026, common burger assembly = ₹26.88)
 * 3. Consolidated Sales & Expense Tracker (Oct–Dec 2026 + Capital/Sept)
 */
object SmashingSeedData {

    val menuItems: List<MenuItemEntity> = listOf(
        // --- BURGERS (Common assembly ₹26.88 + filling cost from PDF) ---
        MenuItemEntity(
            id = "BRG_ALOO",
            name = "Mr. Aloo Smash",
            category = "Burgers",
            description = "Chatpata bhaji-style masala aloo with veggies & sauces in a soft bun.",
            sellingPrice = 110.0,
            cogs = 47.00,
            costStatus = "Provisional",
            note = "Common ₹26.88 + Filling ~₹20.12 (range ₹45-49). 6×90g/batch."
        ),
        MenuItemEntity(
            id = "BRG_PANEER",
            name = "Mr. Paneer Makhani",
            category = "Burgers",
            description = "Soft paneer chunks & veggies in sweet-spicy makhani sauce.",
            sellingPrice = 140.0,
            cogs = 54.56,
            costStatus = "Provisional",
            note = "Printed menu ₹140 (PDF draft ₹120). Common ₹26.88 + Filling ~₹27.68."
        ),
        MenuItemEntity(
            id = "BRG_VEGGIE",
            name = "Mr. Veggie Smash",
            category = "Burgers",
            description = "Paneer and veggies tossed in pizza sauce in a soft bun.",
            sellingPrice = 140.0,
            cogs = 53.48,
            costStatus = "Provisional",
            note = "Common ₹26.88 + Pizza Punch filling ~₹26.60 (range ₹50.50-57.50)."
        ),
        MenuItemEntity(
            id = "BRG_KEEMA",
            name = "Mr. Keema Smash",
            category = "Burgers",
            description = "Juicy & spicy nutri keema with veggies and sauces in a soft bun.",
            sellingPrice = 160.0,
            cogs = 37.02,
            isBestSeller = true,
            costStatus = "Confirmed",
            note = "Best unit economics! Confirmed 1.6kg batch, 90g portion. Printed menu ₹160 (PDF ₹140)."
        ),
        MenuItemEntity(
            id = "BRG_CHAAP",
            name = "Mr. Chaap Smash",
            category = "Burgers",
            description = "Juicy tandoori chaap chunks with sauces in a soft bun.",
            sellingPrice = 160.0,
            cogs = 43.24,
            costStatus = "Provisional",
            note = "Common ₹26.88 + Chaap filling ~₹16.36 (range ₹40-47)."
        ),
        MenuItemEntity(
            id = "BRG_MUSH",
            name = "Chilli Cheese Mushroom",
            category = "Burgers",
            description = "Chilli cheese mushroom filling served in a soft toasted bun.",
            sellingPrice = 170.0,
            cogs = 53.00,
            costStatus = "Provisional",
            note = "Printed menu ₹170 (PDF ₹160). Common ₹26.88 + Mushroom filling ~₹26.12."
        ),

        // --- FRANKIES (Tortilla base ~₹23 + same filling costs) ---
        MenuItemEntity(
            id = "FRK_ALOO",
            name = "Aloo Frankie",
            category = "Frankies",
            description = "Chatpata bhaji-style masala aloo with sauces in a toasted tortilla.",
            sellingPrice = 120.0,
            cogs = 43.50,
            costStatus = "Estimated",
            note = "Est. wrap base + Aloo filling (~₹20.12)."
        ),
        MenuItemEntity(
            id = "FRK_PANEER",
            name = "Paneer Makhani Frankie",
            category = "Frankies",
            description = "Soft paneer chunks & veggies in makhani sauce wrapped in tortilla.",
            sellingPrice = 150.0,
            cogs = 51.00,
            costStatus = "Estimated",
            note = "Est. wrap base + Paneer Makhani filling (~₹27.68)."
        ),
        MenuItemEntity(
            id = "FRK_PIZZA",
            name = "Pizza Punch Frankie",
            category = "Frankies",
            description = "Paneer and veggies tossed in pizza sauce in a toasted tortilla.",
            sellingPrice = 160.0,
            cogs = 50.00,
            costStatus = "Estimated",
            note = "Est. wrap base + Pizza Punch filling (~₹26.60)."
        ),
        MenuItemEntity(
            id = "FRK_KEEMA",
            name = "Keema Frankie",
            category = "Frankies",
            description = "Juicy & spicy nutri keema with veggies wrapped in a tortilla.",
            sellingPrice = 170.0,
            cogs = 35.00,
            costStatus = "Estimated",
            note = "Est. wrap base + confirmed Keema filling (~₹10.14)."
        ),
        MenuItemEntity(
            id = "FRK_CHAAP",
            name = "Chaap Frankie",
            category = "Frankies",
            description = "Juicy tandoori chaap chunks with veggies & sauces in a tortilla.",
            sellingPrice = 170.0,
            cogs = 40.50,
            isBestSeller = true,
            costStatus = "Estimated",
            note = "Menu Best Seller! Est. wrap base + Chaap filling (~₹16.36)."
        ),
        MenuItemEntity(
            id = "FRK_MUSH",
            name = "Chilli Cheese Mush Frankie",
            category = "Frankies",
            description = "Chilli cheese mushroom filling wrapped in a toasted tortilla.",
            sellingPrice = 180.0,
            cogs = 49.50,
            costStatus = "Estimated",
            note = "Est. wrap base + Mushroom filling (~₹26.12)."
        ),

        // --- SANDWICHES ---
        MenuItemEntity(
            id = "SND_PIZZA",
            name = "Pizza Punch Sandwich",
            category = "Sandwiches",
            description = "Grilled sandwich loaded with paneer, veggies & pizza sauce.",
            sellingPrice = 180.0,
            cogs = 62.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "SND_CHEESE",
            name = "Grilled Cheese Sandwich",
            category = "Sandwiches",
            description = "Rich melted cheese blend grilled golden in butter.",
            sellingPrice = 180.0,
            cogs = 56.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "SND_PANEER",
            name = "Makhani Paneer Sandwich",
            category = "Sandwiches",
            description = "Toasted sandwich filled with makhani paneer and veggies.",
            sellingPrice = 200.0,
            cogs = 66.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "SND_MUSH",
            name = "Chilli Cheese Mush Sandwich",
            category = "Sandwiches",
            description = "Grilled jumbo sandwich with chilli cheese mushroom filling.",
            sellingPrice = 210.0,
            cogs = 68.00,
            costStatus = "Estimated"
        ),

        // --- FRIES ---
        MenuItemEntity(
            id = "FRS_SALT",
            name = "Salted Fries",
            category = "Fries",
            description = "Crispy golden fries dusted with sea salt.",
            sellingPrice = 110.0,
            cogs = 32.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "FRS_PERI",
            name = "Peri Peri Fries",
            category = "Fries",
            description = "Golden fries tossed in house wholesale peri peri masala.",
            sellingPrice = 120.0,
            cogs = 36.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "FRS_CHEESE",
            name = "Cheesy Overloaded Fries",
            category = "Fries",
            description = "Crisp fries drowned in liquid cheese & masala herbs.",
            sellingPrice = 150.0,
            cogs = 49.00,
            costStatus = "Estimated"
        ),

        // --- SIDES ---
        MenuItemEntity(
            id = "SDS_BITES",
            name = "Cheesy Potato Bites (12 pcs)",
            category = "Sides",
            description = "Twelve bite-sized crispy cheesy potato poppers.",
            sellingPrice = 120.0,
            cogs = 42.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "SDS_NACHOS",
            name = "Cheese Loaded Nachos",
            category = "Sides",
            description = "Crisp nachos topped with liquid cheese & spicy salsa.",
            sellingPrice = 130.0,
            cogs = 44.00,
            isNew = true,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "SDS_CORN",
            name = "Cheese Corn Balls (6 pcs)",
            category = "Sides",
            description = "Six golden-fried cheese & sweet corn spheres.",
            sellingPrice = 140.0,
            cogs = 48.00,
            isNew = true,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "SDS_SOYA",
            name = "Soya Popcorn",
            category = "Sides",
            description = "Crunchy masala-coated soya chunks.",
            sellingPrice = 150.0,
            cogs = 40.00,
            isNew = true,
            costStatus = "Estimated"
        ),

        // --- DRINKS ---
        MenuItemEntity(
            id = "DRK_BANTA",
            name = "Nimbu Masala Banta",
            category = "Drinks",
            description = "Classic Delhi street-style fizzy masala lemon soda.",
            sellingPrice = 70.0,
            cogs = 18.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "DRK_VIRGIN",
            name = "Virgin Mojito",
            category = "Drinks",
            description = "Chilled mint, fresh lime & sparkling soda refresher.",
            sellingPrice = 100.0,
            cogs = 22.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "DRK_GUAVA",
            name = "Red Chilli Guava Mojito",
            category = "Drinks",
            description = "Tangy pink guava fizz with a mild chilli-salt rim.",
            sellingPrice = 100.0,
            cogs = 25.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "DRK_MELON",
            name = "Watermelon Mojito",
            category = "Drinks",
            description = "Refreshing watermelon cooler with mint & lime.",
            sellingPrice = 100.0,
            cogs = 24.00,
            costStatus = "Estimated"
        ),

        // --- MEAL COMBOS (Includes Salted Fries + Any Mojito) ---
        MenuItemEntity(
            id = "MEL_ALOO_B",
            name = "Aloo Smash Burger Meal",
            category = "Meals",
            description = "Mr. Aloo Smash + Salted Fries + Any Mojito.",
            sellingPrice = 300.0,
            cogs = 103.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "MEL_ALOO_F",
            name = "Aloo Frankie Meal",
            category = "Meals",
            description = "Aloo Frankie + Salted Fries + Any Mojito.",
            sellingPrice = 310.0,
            cogs = 99.50,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "MEL_PANEER_B",
            name = "Paneer Makhani Burger Meal",
            category = "Meals",
            description = "Mr. Paneer Makhani + Salted Fries + Any Mojito.",
            sellingPrice = 330.0,
            cogs = 110.56,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "MEL_PANEER_F",
            name = "Paneer Makhani Frankie Meal",
            category = "Meals",
            description = "Paneer Makhani Frankie + Salted Fries + Any Mojito.",
            sellingPrice = 340.0,
            cogs = 107.00,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "MEL_KEEMA_B",
            name = "Keema Smash Burger Meal",
            category = "Meals",
            description = "Mr. Keema Smash + Salted Fries + Any Mojito.",
            sellingPrice = 350.0,
            cogs = 93.02,
            isBestSeller = true,
            costStatus = "Estimated"
        ),
        MenuItemEntity(
            id = "MEL_KEEMA_F",
            name = "Keema Frankie Meal",
            category = "Meals",
            description = "Keema Frankie + Salted Fries + Any Mojito.",
            sellingPrice = 360.0,
            cogs = 91.00,
            costStatus = "Estimated"
        )
    )

    val inventoryItems: List<InventoryItemEntity> = listOf(
        // Assembly & Packaging (Core Daily)
        InventoryItemEntity("INV_BUN", "Burger Bun", "Assembly", "pcs", 42.0, 50.0, 10.0, "Confirmed"),
        InventoryItemEntity("INV_TORTILLA", "Tortilla Wrap", "Assembly", "pcs", 36.0, 30.0, 12.0, "Working Avg"),
        InventoryItemEntity("INV_PACK", "Burger Packaging Box", "Packaging", "pcs", 55.0, 60.0, 5.0, "Confirmed"),
        InventoryItemEntity("INV_LETTUCE", "Lettuce (per burger)", "Assembly", "srv", 48.0, 35.0, 2.0, "Confirmed"),
        InventoryItemEntity("INV_SAUCE", "Assembly Sauces", "Assembly", "srv", 65.0, 40.0, 5.0, "Confirmed"),
        InventoryItemEntity("INV_LIQ_CHEESE", "Liquid Cheese", "Assembly", "kg", 2.4, 2.0, 190.0, "Confirmed"),
        InventoryItemEntity("INV_BUTTER_GAS", "Butter & Grilling Allowance", "Assembly", "srv", 80.0, 40.0, 2.0, "Confirmed"),

        // Core Proteins & Base
        InventoryItemEntity("INV_PANEER", "Paneer", "Core", "kg", 1.8, 2.5, 360.0, "Confirmed"),
        InventoryItemEntity("INV_KEEMA", "Dry Soya Keema", "Core", "kg", 4.5, 2.0, 120.0, "Confirmed"),
        InventoryItemEntity("INV_CHAAP", "Soya Chaap", "Core", "kg", 3.2, 2.5, 100.0, "Confirmed"),
        InventoryItemEntity("INV_NUTRI", "Nutri Chunks", "Core", "kg", 2.0, 1.5, 120.0, "Confirmed"),
        InventoryItemEntity("INV_OIL", "Cooking Oil", "Core", "L", 7.0, 5.0, 150.0, "Confirmed"),
        InventoryItemEntity("INV_GHEE", "Ghee (900g tin rate)", "Core", "kg", 1.2, 1.0, 888.89, "Confirmed"),
        InventoryItemEntity("INV_SALT", "Salt", "Core", "kg", 2.5, 1.0, 35.0, "Confirmed"),
        InventoryItemEntity("INV_SUGAR", "Sugar", "Core", "kg", 2.0, 1.0, 50.0, "Confirmed"),

        // Fresh Vegetables
        InventoryItemEntity("INV_POTATO", "Potato", "Vegetable", "kg", 9.0, 6.0, 22.0, "Working Avg"),
        InventoryItemEntity("INV_ONION", "Onion", "Vegetable", "kg", 6.5, 5.0, 50.0, "Working Avg"),
        InventoryItemEntity("INV_TOMATO", "Tomato", "Vegetable", "kg", 4.0, 3.0, 33.0, "Working Avg"),
        InventoryItemEntity("INV_MUSHROOM", "Mushroom (Packet)", "Vegetable", "pack", 3.0, 5.0, 45.0, "Working Avg"),
        InventoryItemEntity("INV_CAPSICUM", "Green Capsicum", "Vegetable", "kg", 2.0, 1.5, 70.0, "Working Avg"),
        InventoryItemEntity("INV_CARROT", "Carrot", "Vegetable", "kg", 2.0, 1.5, 50.0, "Working Avg"),
        InventoryItemEntity("INV_GARLIC", "Garlic", "Vegetable", "kg", 0.6, 0.5, 320.0, "Working Avg"),
        InventoryItemEntity("INV_GINGER", "Ginger", "Vegetable", "kg", 0.7, 0.5, 100.0, "Working Avg"),

        // Masalas (Wholesale priority vs Metro fallback)
        InventoryItemEntity("INV_PERI", "Peri Peri Masala", "Masala", "kg", 0.6, 0.5, 380.0, "Wholesale"),
        InventoryItemEntity("INV_CHAAT", "Chaat Masala", "Masala", "kg", 0.8, 0.4, 165.0, "Wholesale"),
        InventoryItemEntity("INV_PAVBHAJI", "Pav Bhaji Masala", "Masala", "kg", 0.7, 0.4, 600.0, "Wholesale"),
        InventoryItemEntity("INV_KKING", "Kitchen King Masala", "Masala", "kg", 0.6, 0.4, 600.0, "Wholesale"),
        InventoryItemEntity("INV_GARAM", "Garam Masala", "Masala", "kg", 0.4, 0.3, 820.0, "Wholesale"),
        InventoryItemEntity("INV_CHILLI", "Regular Chilli Powder", "Masala", "kg", 0.9, 0.4, 260.0, "Wholesale"),
        InventoryItemEntity("INV_TURMERIC", "Turmeric Powder", "Masala", "kg", 0.9, 0.4, 280.0, "Wholesale"),
        InventoryItemEntity("INV_BLKPEP", "Black Pepper Powder", "Masala", "kg", 0.3, 0.2, 1040.0, "Confirmed"),
        InventoryItemEntity("INV_KASHMIRI", "Kashmiri/Deggi Chilli", "Masala", "kg", 0.25, 0.2, 1235.0, "Metro"),
        InventoryItemEntity("INV_CORIANDER_P", "Coriander Powder", "Masala", "kg", 0.5, 0.3, 335.96, "Metro"),
        InventoryItemEntity("INV_CUMIN_P", "Cumin Powder", "Masala", "kg", 0.35, 0.3, 599.90, "Metro"),

        // Beverages & Fries Stock
        InventoryItemEntity("INV_FRIES_RAW", "Frozen Fries", "Core", "kg", 5.5, 4.0, 145.0, "Working Avg"),
        InventoryItemEntity("INV_BANTA_BTL", "Banta / Soda Bottles", "Beverage", "pcs", 18.0, 24.0, 12.0, "Working Avg")
    )

    val recipeLines: List<RecipeLineEntity> = listOf(
        // Burgers share common assembly: 1 bun, 1 pack, 1 lettuce srv, 1 sauce srv, 0.0125 kg liquid cheese, 1 butter/gas srv
        RecipeLineEntity("BRG_ALOO", "INV_BUN", 1.0),
        RecipeLineEntity("BRG_ALOO", "INV_PACK", 1.0),
        RecipeLineEntity("BRG_ALOO", "INV_LETTUCE", 1.0),
        RecipeLineEntity("BRG_ALOO", "INV_SAUCE", 1.0),
        RecipeLineEntity("BRG_ALOO", "INV_LIQ_CHEESE", 0.0125),
        RecipeLineEntity("BRG_ALOO", "INV_POTATO", 0.09),

        RecipeLineEntity("BRG_PANEER", "INV_BUN", 1.0),
        RecipeLineEntity("BRG_PANEER", "INV_PACK", 1.0),
        RecipeLineEntity("BRG_PANEER", "INV_LETTUCE", 1.0),
        RecipeLineEntity("BRG_PANEER", "INV_SAUCE", 1.0),
        RecipeLineEntity("BRG_PANEER", "INV_LIQ_CHEESE", 0.0125),
        RecipeLineEntity("BRG_PANEER", "INV_PANEER", 0.04),

        RecipeLineEntity("BRG_VEGGIE", "INV_BUN", 1.0),
        RecipeLineEntity("BRG_VEGGIE", "INV_PACK", 1.0),
        RecipeLineEntity("BRG_VEGGIE", "INV_LETTUCE", 1.0),
        RecipeLineEntity("BRG_VEGGIE", "INV_SAUCE", 1.0),
        RecipeLineEntity("BRG_VEGGIE", "INV_LIQ_CHEESE", 0.0125),
        RecipeLineEntity("BRG_VEGGIE", "INV_PANEER", 0.04),
        RecipeLineEntity("BRG_VEGGIE", "INV_CAPSICUM", 0.03),

        RecipeLineEntity("BRG_KEEMA", "INV_BUN", 1.0),
        RecipeLineEntity("BRG_KEEMA", "INV_PACK", 1.0),
        RecipeLineEntity("BRG_KEEMA", "INV_LETTUCE", 1.0),
        RecipeLineEntity("BRG_KEEMA", "INV_SAUCE", 1.0),
        RecipeLineEntity("BRG_KEEMA", "INV_LIQ_CHEESE", 0.0125),
        RecipeLineEntity("BRG_KEEMA", "INV_KEEMA", 0.02),

        RecipeLineEntity("BRG_CHAAP", "INV_BUN", 1.0),
        RecipeLineEntity("BRG_CHAAP", "INV_PACK", 1.0),
        RecipeLineEntity("BRG_CHAAP", "INV_LETTUCE", 1.0),
        RecipeLineEntity("BRG_CHAAP", "INV_SAUCE", 1.0),
        RecipeLineEntity("BRG_CHAAP", "INV_LIQ_CHEESE", 0.0125),
        RecipeLineEntity("BRG_CHAAP", "INV_CHAAP", 0.04),

        RecipeLineEntity("BRG_MUSH", "INV_BUN", 1.0),
        RecipeLineEntity("BRG_MUSH", "INV_PACK", 1.0),
        RecipeLineEntity("BRG_MUSH", "INV_LETTUCE", 1.0),
        RecipeLineEntity("BRG_MUSH", "INV_SAUCE", 1.0),
        RecipeLineEntity("BRG_MUSH", "INV_LIQ_CHEESE", 0.025),
        RecipeLineEntity("BRG_MUSH", "INV_MUSHROOM", 0.25),

        // Frankies
        RecipeLineEntity("FRK_ALOO", "INV_TORTILLA", 1.0),
        RecipeLineEntity("FRK_ALOO", "INV_POTATO", 0.09),
        RecipeLineEntity("FRK_ALOO", "INV_SAUCE", 1.0),

        RecipeLineEntity("FRK_PANEER", "INV_TORTILLA", 1.0),
        RecipeLineEntity("FRK_PANEER", "INV_PANEER", 0.04),
        RecipeLineEntity("FRK_PANEER", "INV_SAUCE", 1.0),

        RecipeLineEntity("FRK_PIZZA", "INV_TORTILLA", 1.0),
        RecipeLineEntity("FRK_PIZZA", "INV_PANEER", 0.04),
        RecipeLineEntity("FRK_PIZZA", "INV_SAUCE", 1.0),

        RecipeLineEntity("FRK_KEEMA", "INV_TORTILLA", 1.0),
        RecipeLineEntity("FRK_KEEMA", "INV_KEEMA", 0.02),
        RecipeLineEntity("FRK_KEEMA", "INV_SAUCE", 1.0),

        RecipeLineEntity("FRK_CHAAP", "INV_TORTILLA", 1.0),
        RecipeLineEntity("FRK_CHAAP", "INV_CHAAP", 0.04),
        RecipeLineEntity("FRK_CHAAP", "INV_SAUCE", 1.0),

        RecipeLineEntity("FRK_MUSH", "INV_TORTILLA", 1.0),
        RecipeLineEntity("FRK_MUSH", "INV_MUSHROOM", 0.25),
        RecipeLineEntity("FRK_MUSH", "INV_LIQ_CHEESE", 0.02),

        // Fries & Drinks
        RecipeLineEntity("FRS_SALT", "INV_FRIES_RAW", 0.15),
        RecipeLineEntity("FRS_PERI", "INV_FRIES_RAW", 0.15),
        RecipeLineEntity("FRS_PERI", "INV_PERI", 0.008),
        RecipeLineEntity("FRS_CHEESE", "INV_FRIES_RAW", 0.15),
        RecipeLineEntity("FRS_CHEESE", "INV_LIQ_CHEESE", 0.04),

        RecipeLineEntity("DRK_BANTA", "INV_BANTA_BTL", 1.0),
        RecipeLineEntity("DRK_VIRGIN", "INV_BANTA_BTL", 1.0),
        RecipeLineEntity("DRK_GUAVA", "INV_BANTA_BTL", 1.0),
        RecipeLineEntity("DRK_MELON", "INV_BANTA_BTL", 1.0),

        // Meals
        RecipeLineEntity("MEL_ALOO_B", "INV_BUN", 1.0),
        RecipeLineEntity("MEL_ALOO_B", "INV_PACK", 1.0),
        RecipeLineEntity("MEL_ALOO_B", "INV_FRIES_RAW", 0.15),
        RecipeLineEntity("MEL_ALOO_B", "INV_BANTA_BTL", 1.0),

        RecipeLineEntity("MEL_PANEER_B", "INV_BUN", 1.0),
        RecipeLineEntity("MEL_PANEER_B", "INV_PANEER", 0.04),
        RecipeLineEntity("MEL_PANEER_B", "INV_FRIES_RAW", 0.15),
        RecipeLineEntity("MEL_PANEER_B", "INV_BANTA_BTL", 1.0),

        RecipeLineEntity("MEL_KEEMA_B", "INV_BUN", 1.0),
        RecipeLineEntity("MEL_KEEMA_B", "INV_KEEMA", 0.02),
        RecipeLineEntity("MEL_KEEMA_B", "INV_FRIES_RAW", 0.15),
        RecipeLineEntity("MEL_KEEMA_B", "INV_BANTA_BTL", 1.0)
    )

    // Historical Monthly Summary directly from SB Sale Tracker & Expense Report MD
    val monthlyHistory: List<MonthlyHistoryEntity> = listOf(
        MonthlyHistoryEntity(
            monthKey = "2026-09",
            label = "Sept (Capital)",
            totalItemsSold = 0,
            totalCustomers = 0,
            baseSales = 800000.0,
            baseExpenses = 650000.0,
            isCapitalPeriod = true
        ),
        MonthlyHistoryEntity(
            monthKey = "2026-10",
            label = "Oct 2026",
            totalItemsSold = 1684,
            totalCustomers = 949,
            baseSales = 202705.0,
            baseExpenses = 199796.0
        ),
        MonthlyHistoryEntity(
            monthKey = "2026-11",
            label = "Nov 2026",
            totalItemsSold = 1083,
            totalCustomers = 681,
            baseSales = 130761.0,
            baseExpenses = 260427.0
        ),
        MonthlyHistoryEntity(
            monthKey = "2026-12",
            label = "Dec 2026",
            totalItemsSold = 479,
            totalCustomers = 271,
            baseSales = 66520.0,
            baseExpenses = 127690.0
        )
    )

    // Key recent December & November 2026 real expenses from the attached report
    // Marked isHistoricalSeed = true so they don't double-count against MonthlyHistoryEntity baseExpenses
    val seededExpenses: List<ExpenseEntryEntity> = listOf(
        ExpenseEntryEntity("HIST_D17_1", 1797480000000L, "2026-12-17", "2026-12", "Chef", "Advance to Vijay and Manoj", "Aakash", 3000.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D16_2", 1797393600000L, "2026-12-16", "2026-12", "Kitchen", "Plenum Printout new & Misc", "Aakash", 3746.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D16_1", 1797390000000L, "2026-12-16", "2026-12", "Kitchen", "Paneer purchase", "Jatin", 186.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D15_2", 1797307200000L, "2026-12-15", "2026-12", "Business", "Police monthly", "Aakash", 2500.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D15_1", 1797303600000L, "2026-12-15", "2026-12", "Kitchen", "Kitchen Item, Rickshaw, Porter, Zepto", "Jatin", 2710.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D14_2", 1797220800000L, "2026-12-14", "2026-12", "Kitchen", "Lucky Marketing, Metro Mall, BlinkIT", "Aakash", 20353.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D14_1", 1797217200000L, "2026-12-14", "2026-12", "Kitchen", "Petrol, Plumber, Paneer, Chaap, Decloger", "Jatin", 2250.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D13_2", 1797134400000L, "2026-12-13", "2026-12", "Chef", "Advance to Manoj and Vijay", "Aakash", 8500.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D13_1", 1797130800000L, "2026-12-13", "2026-12", "Kitchen", "Zepto & Plumber", "Aakash", 3527.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_D11_1", 1796958000000L, "2026-12-11", "2026-12", "Kitchen", "Misc & Furniture", "Aakash", 11636.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_N30_1", 1796000000000L, "2026-11-30", "2026-11", "Chef", "Vijay Salary (November)", "Aakash", 27500.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_N30_2", 1795996400000L, "2026-11-30", "2026-11", "Chef", "Manoj Salary (November)", "Aakash", 5850.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_N30_3", 1795992800000L, "2026-11-30", "2026-11", "Utilities", "Electricity bill", "Jatin", 6840.0, isHistoricalSeed = true, syncStatus = "SYNCED"),
        ExpenseEntryEntity("HIST_N13_1", 1794528000000L, "2026-11-13", "2026-11", "Rent", "Advance for New shop", "Aakash", 30000.0, isHistoricalSeed = true, syncStatus = "SYNCED")
    )

    // Historical owner spend totals from Expense report-8.xlsx (Oct-Dec operating breakdown estimate)
    val historicalJatinTotal = 212450.0
    val historicalAakashTotal = 375463.0

    val employees: List<EmployeeEntity> = listOf(
        EmployeeEntity(
            id = "EMP_VIJAY",
            name = "Vijay",
            role = "Chef",
            phone = "",
            monthlySalary = 27500.0,
            joiningDate = "2026-09-15",
            status = "Active",
            notes = "Head smash chef • Paid Nov salary ₹27,500"
        ),
        EmployeeEntity(
            id = "EMP_MANOJ",
            name = "Manoj",
            role = "Chef",
            phone = "",
            monthlySalary = 12500.0,
            joiningDate = "2026-10-01",
            status = "Active",
            notes = "Prep & line chef • Check monthly advances"
        ),
        EmployeeEntity(
            id = "EMP_ROHIT",
            name = "Rohit",
            role = "Helper",
            phone = "",
            monthlySalary = 9000.0,
            joiningDate = "2026-11-01",
            status = "Active",
            notes = "Kitchen support & packing"
        ),
        EmployeeEntity(
            id = "EMP_AAKASH",
            name = "Aakash",
            role = "Partner",
            phone = "",
            monthlySalary = 0.0,
            joiningDate = "2026-09-01",
            status = "Active",
            notes = "Co-owner • Procurement & operations"
        ),
        EmployeeEntity(
            id = "EMP_JATIN",
            name = "Jatin",
            role = "Partner",
            phone = "",
            monthlySalary = 0.0,
            joiningDate = "2026-09-01",
            status = "Active",
            notes = "Co-owner • Finance & expansion"
        )
    )
}
