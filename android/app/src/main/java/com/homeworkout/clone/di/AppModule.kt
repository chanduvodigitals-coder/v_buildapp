package com.homeworkout.clone.di

import android.content.Context
import androidx.room.Room
import com.homeworkout.clone.BuildConfig
import com.homeworkout.clone.data.local.AppDatabase
import com.homeworkout.clone.data.local.PreferencesStore
import com.homeworkout.clone.data.remote.HomeWorkoutApi
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.runBlocking
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(context, AppDatabase::class.java, "homeworkout_local.db")
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideCatalogDao(db: AppDatabase) = db.catalogDao()

    @Provides
    fun provideOutboxDao(db: AppDatabase) = db.outboxDao()

    @Provides
    fun provideReminderDao(db: AppDatabase) = db.reminderDao()

    @Provides
    @Singleton
    fun provideOkHttp(prefs: PreferencesStore): OkHttpClient {
        val authInterceptor = Interceptor { chain ->
            val token = runBlocking { prefs.getAccessToken() }
            val req = if (!token.isNullOrBlank()) {
                chain.request().newBuilder()
                    .header("Authorization", "Bearer $token")
                    .build()
            } else {
                chain.request()
            }
            chain.proceed(req)
        }

        val logging = HttpLoggingInterceptor().apply {
            level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
        }

        return OkHttpClient.Builder()
            .addInterceptor(authInterceptor)
            .addInterceptor(logging)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()
    }

    @Provides
    @Singleton
    fun provideRetrofit(client: OkHttpClient): Retrofit {
        return Retrofit.Builder()
            .baseUrl(BuildConfig.API_BASE_URL)
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }

    @Provides
    @Singleton
    fun provideApi(retrofit: Retrofit): HomeWorkoutApi = retrofit.create(HomeWorkoutApi::class.java)
}
