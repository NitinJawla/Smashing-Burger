package com.example.data.local

/**
 * Clean master seed data for Smashing Burger (Vivek Vihar, Delhi).
 * Contains ONLY Menu catalog (33 items) and Employee directory (5 staff).
 * Zero historical sales, expenses, or inventory records are preloaded so the app starts fresh.
 */
object SmashingSeedData {

    val menuItems: List<MenuItemEntity> = listOf(
        // --- BURGERS (Common assembly ₹26.88 + filling cost) ---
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
            note = "Printed menu ₹140. Common ₹26.88 + Filling ~₹27.68."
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
            note = "Confirmed 1.6kg batch, 90g portion. Printed menu ₹160."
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
            note = "Printed menu ₹170. Common ₹26.88 + Mushroom filling ~₹26.12."
        ),

        // --- FRANKIES ---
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

    val employees: List<EmployeeEntity> = listOf(
        EmployeeEntity(
            id = "EMP_VIJAY",
            name = "Vijay",
            role = "Chef",
            phone = "",
            monthlySalary = 27500.0,
            joiningDate = "2026-09-15",
            status = "Active",
            notes = "Head smash chef"
        ),
        EmployeeEntity(
            id = "EMP_MANOJ",
            name = "Manoj",
            role = "Chef",
            phone = "",
            monthlySalary = 12500.0,
            joiningDate = "2026-10-01",
            status = "Active",
            notes = "Prep & line chef"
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
