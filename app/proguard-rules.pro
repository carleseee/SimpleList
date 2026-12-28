# Firebase/Firestore model classes are created and populated by reflection.
-keep class com.carlese.simplelist.app.data.model.** { *; }
-keepattributes Signature,InnerClasses,EnclosingMethod

# Room/WorkManager generated database implementations are loaded by reflection.
-keep class * extends androidx.room.RoomDatabase {
    <init>();
}
-keep class androidx.work.impl.WorkDatabase_Impl { *; }

# WorkManager instantiates workers by reflection.
-keep class * extends androidx.work.ListenableWorker {
    <init>(...);
}
