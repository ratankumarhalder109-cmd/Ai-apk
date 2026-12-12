# Keep OkHttp and JSON payload classes
-dontwarn okhttp3.**
-dontwarn okio.**
-keepattributes Signature,InnerClasses,EnclosingMethod

# Keep Play Billing AIDL classes
-keep class com.android.vending.billing.** { *; }
-keep class com.android.billingclient.api.** { *; }
