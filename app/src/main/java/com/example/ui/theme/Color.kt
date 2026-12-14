package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Orange & White Daylight Colour System
val WarmAlabaster = Color(0xFFF8FAFC)          // Screen Canvas
val PureWhite = Color(0xFFFFFFFF)              // Card Surface
val CardBorder = Color(0xFFCBD5E1)             // 1dp Card & Drawer Border
val SoftDivider = Color(0xFFE2E8F0)            // Subtle hairlines
val SurfaceSubtle = Color(0xFFF1F5F9)          // Subtle muted chip/track background

val BlazeOrange = Color(0xFFD9480F)            // Primary Brand / CTA
val BurntRust = Color(0xFF9A3412)              // Pressed / High-emphasis Badges (>7:1 contrast with white)
val WarmApricotWash = Color(0xFFFFF7ED)        // Soft Orange Tint (selected chips / highlights)
val ApricotBorder = Color(0xFFFDBA74)          // Subtle warm accent border

val PrimarySlateInk = Color(0xFF0F172A)        // Primary Ink
val SecondaryCharcoalInk = Color(0xFF334155)   // Secondary Ink

// Semantic Status Tokens
val StatusPendingAmber = Color(0xFFB45309)     // Draft / Pending text & icon
val StatusPendingBg = Color(0xFFFEF3C7)        // Draft / Pending pill background
val StatusConfirmedEmerald = Color(0xFF15803D) // Confirmed / Paid text & icon
val StatusConfirmedBg = Color(0xFFDCFCE7)      // Confirmed / Paid pill background
val StatusCancelledCrimson = Color(0xFFB91C1C) // Cancelled / Overdue text & icon
val StatusCancelledBg = Color(0xFFFEE2E2)      // Cancelled / Overdue pill background

// Semantic Aliases mapped cleanly to the Orange & White Daylight System
val ForestInk = PrimarySlateInk
val ForestSurfaceDark = Color(0xFF1E293B)
val EmeraldPrimary = StatusConfirmedEmerald
val EmeraldBright = Color(0xFF22C55E)
val EmeraldDarkAccent = Color(0xFFFB923C)
val SageTint = StatusConfirmedBg
val SageDeep = StatusConfirmedEmerald

val WarmSand = SurfaceSubtle
val MutedSlate = SecondaryCharcoalInk
val HairlineBorder = CardBorder

val AmberOchre = StatusPendingAmber
val AmberGold = Color(0xFFF59E0B)
val AmberContainer = StatusPendingBg
val AmberOnContainer = StatusPendingAmber

val TerracottaError = StatusCancelledCrimson
val TerracottaContainer = StatusCancelledBg

// Harmonious Dark Theme Fallback Tokens
val ObsidianCanvas = Color(0xFF0F172A)
val ObsidianCard = Color(0xFF1E293B)
val ObsidianCardHigh = Color(0xFF334155)
val DarkTextPrimary = Color(0xFFF8FAFC)
val DarkTextSecondary = Color(0xFFCBD5E1)
val DarkHairline = Color(0xFF475569)
