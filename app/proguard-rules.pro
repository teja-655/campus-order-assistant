# Keep model classes and tools unobfuscated if R8/ProGuard is enabled later
-keep class com.dsce.aiml.orderassistant.model.** { *; }
-keep class com.dsce.aiml.orderassistant.tool.** { *; }
