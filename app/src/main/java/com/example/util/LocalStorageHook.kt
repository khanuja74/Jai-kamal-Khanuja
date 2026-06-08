package com.example.util

import android.content.Context
import com.example.data.Product
import com.example.data.SaleTransaction
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

object LocalStorageHook {
    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    private const val PREFS_NAME = "AppConfigPrefs"
    private const val KEY_PRODUCTS = "local_storage_products"
    private const val KEY_SALES = "local_storage_sales"
    private const val KEY_LAST_SYNC = "local_storage_last_sync"

    fun persistInventoryAndSales(context: Context, products: List<Product>, sales: List<SaleTransaction>) {
        try {
            val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            
            // Serialize products
            val productListType = Types.newParameterizedType(List::class.java, Product::class.java)
            val productAdapter = moshi.adapter<List<Product>>(productListType)
            val productsJson = productAdapter.toJson(products)

            // Serialize sales
            val salesListType = Types.newParameterizedType(List::class.java, SaleTransaction::class.java)
            val salesAdapter = moshi.adapter<List<SaleTransaction>>(salesListType)
            val salesJson = salesAdapter.toJson(sales)

            sharedPrefs.edit()
                .putString(KEY_PRODUCTS, productsJson)
                .putString(KEY_SALES, salesJson)
                .putLong(KEY_LAST_SYNC, System.currentTimeMillis())
                .apply()
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun restoreInventoryAndSales(context: Context): Pair<List<Product>, List<SaleTransaction>>? {
        return try {
            val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val productsJson = sharedPrefs.getString(KEY_PRODUCTS, null)
            val salesJson = sharedPrefs.getString(KEY_SALES, null)

            if (productsJson == null && salesJson == null) return null

            val products = if (productsJson != null) {
                val productListType = Types.newParameterizedType(List::class.java, Product::class.java)
                val productAdapter = moshi.adapter<List<Product>>(productListType)
                productAdapter.fromJson(productsJson) ?: emptyList()
            } else {
                emptyList()
            }

            val sales = if (salesJson != null) {
                val salesListType = Types.newParameterizedType(List::class.java, SaleTransaction::class.java)
                val salesAdapter = moshi.adapter<List<SaleTransaction>>(salesListType)
                salesAdapter.fromJson(salesJson) ?: emptyList()
            } else {
                emptyList()
            }

            Pair(products, sales)
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getLastSyncTime(context: Context): Long {
        val sharedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return sharedPrefs.getLong(KEY_LAST_SYNC, 0L)
    }
}
