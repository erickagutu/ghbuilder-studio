package com.example.core

import androidx.compose.runtime.Immutable

@Immutable
data class TembezaStrings(
    val langCode: String,
    val tagline: String,
    val greetingPrefix: String,
    val searchHint: String,
    val navHome: String,
    val navOrders: String,
    val navActivity: String,
    val navWallet: String,
    val navProfile: String,
    val serviceRide: String,
    val serviceFood: String,
    val serviceGrocery: String,
    val serviceParcel: String,
    val serviceCourier: String,
    val walletLabel: String,
    val nearbyRestaurants: String,
    val groceryStores: String,
    val recentOrders: String,
    val bookRideCta: String,
    val placeOrderCta: String
) {
    companion object {
        fun forLanguage(lang: String): TembezaStrings =
            if (lang == "sw") {
                TembezaStrings(
                    langCode = "sw",
                    tagline = "Safari Yako. Ununuzi Wako. Usafirishaji Wako. Yote Pamoja.",
                    greetingPrefix = "Hujambo",
                    searchHint = "Tafuta safari, chakula, bidhaa au vifurushi...",
                    navHome = "Nyumbani",
                    navOrders = "Maagizo",
                    navActivity = "Shughuli",
                    navWallet = "Pochi",
                    navProfile = "Wasifu",
                    serviceRide = "Safari",
                    serviceFood = "Chakula",
                    serviceGrocery = "Ununuzi",
                    serviceParcel = "Kifurushi",
                    serviceCourier = "Usafirishaji",
                    walletLabel = "Salio la Pochi",
                    nearbyRestaurants = "Mikahawa Iliyo Karibu",
                    groceryStores = "Maduka ya Bidhaa",
                    recentOrders = "Maagizo ya Hivi Karibuni",
                    bookRideCta = "Agiza Safari",
                    placeOrderCta = "Tuma Agizo"
                )
            } else {
                TembezaStrings(
                    langCode = "en",
                    tagline = "Your Ride. Your Shopping. Your Delivery. All in One.",
                    greetingPrefix = "Jambo",
                    searchHint = "Search rides, Kenyan food, groceries or parcels...",
                    navHome = "Home",
                    navOrders = "Orders",
                    navActivity = "Activity",
                    navWallet = "Wallet",
                    navProfile = "Profile",
                    serviceRide = "Ride",
                    serviceFood = "Food",
                    serviceGrocery = "Grocery",
                    serviceParcel = "Parcel",
                    serviceCourier = "Courier",
                    walletLabel = "Wallet Balance",
                    nearbyRestaurants = "Nearby Restaurants",
                    groceryStores = "Grocery & Supermarkets",
                    recentOrders = "Recent Activity",
                    bookRideCta = "Request Ride",
                    placeOrderCta = "Place Order"
                )
            }
    }
}

fun formatKes(amount: Long): String {
    val formatted = "%,d".format(amount)
    return "KES $formatted"
}

fun formatKes(amount: Int): String = formatKes(amount.toLong())
