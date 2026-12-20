# Winter Arc R8 rules. AndroidX, Room and Compose ship their own consumer rules,
# so this file only holds app-specific keeps.

# Navigation type-safe routes are looked up through kotlinx.serialization.
-keepclassmembers @kotlinx.serialization.Serializable class io.github.acaksoy.winterarc.** {
    *** Companion;
    kotlinx.serialization.KSerializer serializer(...);
}
