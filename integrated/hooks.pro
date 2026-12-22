# The patches call these by name.
-keep class com.feath3red.matcha.hooks.Matcha { public static void boot(android.app.Application,android.content.Context); }
-keep class com.feath3red.matcha.hooks.RegionHooks { public static *** *(...); }
# Everything else, Kotlin included, moves here so it can't replace TikTok's own classes.
-repackageclasses com.feath3red.matcha.hooks.internal
-keep class com.feath3red.matcha.hooks.Feed { public static *** *(...); }
-keep class com.feath3red.matcha.hooks.Badges { public static *** *(...); }
-keep class com.feath3red.matcha.hooks.Player { public static *** *(...); }
-keep class com.feath3red.matcha.hooks.ReleaseBanner { public static void install(android.app.Application); }
-keep class com.feath3red.matcha.hooks.Hold { public static *** *(...); }
-keep class com.feath3red.matcha.hooks.Privacy { public static *** *(...); }
-keep class com.feath3red.matcha.hooks.Daily { public <init>(); public void onReceive(...); }
-keep class com.feath3red.matcha.hooks.Film { public static *** *(...); }
-keep class com.feath3red.matcha.hooks.ModScreen { public <init>(); }
