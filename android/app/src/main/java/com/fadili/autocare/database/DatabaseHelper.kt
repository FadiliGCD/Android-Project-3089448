// DATABASE - 9 TABLES
package com.fadili.autocare.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

class DatabaseHelper(context: Context) : SQLiteOpenHelper(
    context,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {

    companion object {
        const val DATABASE_NAME = "autocare_simple.db"
        const val DATABASE_VERSION = 1
    }

    // Enable foreign key relationships
    override fun onConfigure(db: SQLiteDatabase) {
        super.onConfigure(db)
        db.setForeignKeyConstraintsEnabled(true)
    }

    // Called when the database is first created
    override fun onCreate(db: SQLiteDatabase) {

        // TABLE 1: USER PROFILES ***************************

        db.execSQL(
            """
            CREATE TABLE user_profiles (
                userId INTEGER PRIMARY KEY AUTOINCREMENT,
                fullName TEXT NOT NULL,
                email TEXT,
                phone TEXT,
                createdAt INTEGER NOT NULL
            )
            """.trimIndent()
        )


        // TABLE 2: VEHICLES *******************************

        db.execSQL(
            """
            CREATE TABLE vehicles (
                vehicleId INTEGER PRIMARY KEY AUTOINCREMENT,
                userId INTEGER NOT NULL,
                make TEXT NOT NULL,
                model TEXT NOT NULL,
                year INTEGER NOT NULL,
                registration TEXT NOT NULL,
                mileage INTEGER NOT NULL,
                createdAt INTEGER NOT NULL,

                FOREIGN KEY (userId)
                    REFERENCES user_profiles(userId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_vehicles_userId ON vehicles(userId)"
        )


        // TABLE 3: MAINTENANCE PLANS ***********************

        db.execSQL(
            """
            CREATE TABLE maintenance_plans (
                planId INTEGER PRIMARY KEY AUTOINCREMENT,
                vehicleId INTEGER NOT NULL,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                dueDate INTEGER,
                dueMileage INTEGER,
                status TEXT NOT NULL DEFAULT 'UPCOMING',
                notes TEXT,

                FOREIGN KEY (vehicleId)
                    REFERENCES vehicles(vehicleId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_plans_vehicleId ON maintenance_plans(vehicleId)"
        )

        db.execSQL(
            "CREATE INDEX idx_plans_dueDate ON maintenance_plans(dueDate)"
        )


        // TABLE 4: MAINTENANCE RECORDS *********************

        db.execSQL(
            """
            CREATE TABLE maintenance_records (
                recordId INTEGER PRIMARY KEY AUTOINCREMENT,
                vehicleId INTEGER NOT NULL,
                planId INTEGER,
                category TEXT NOT NULL,
                title TEXT NOT NULL,
                serviceDate INTEGER NOT NULL,
                mileage INTEGER,
                costCents INTEGER NOT NULL DEFAULT 0,
                notes TEXT,
                detailsJson TEXT,

                FOREIGN KEY (vehicleId)
                    REFERENCES vehicles(vehicleId)
                    ON DELETE CASCADE,

                FOREIGN KEY (planId)
                    REFERENCES maintenance_plans(planId)
                    ON DELETE SET NULL
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_records_vehicleId ON maintenance_records(vehicleId)"
        )

        db.execSQL(
            "CREATE INDEX idx_records_planId ON maintenance_records(planId)"
        )

        db.execSQL(
            "CREATE INDEX idx_records_category ON maintenance_records(category)"
        )

        db.execSQL(
            "CREATE INDEX idx_records_serviceDate ON maintenance_records(serviceDate)"
        )


        // TABLE 5: FUEL RECORDS ***************************

        db.execSQL(
            """
            CREATE TABLE fuel_records (
                fuelId INTEGER PRIMARY KEY AUTOINCREMENT,
                vehicleId INTEGER NOT NULL,
                filledAt INTEGER NOT NULL,
                litres REAL NOT NULL,
                totalCostCents INTEGER NOT NULL,
                odometerKm INTEGER NOT NULL,
                fullTank INTEGER NOT NULL DEFAULT 0,
                fuelType TEXT,
                notes TEXT,

                FOREIGN KEY (vehicleId)
                    REFERENCES vehicles(vehicleId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_fuel_vehicleId ON fuel_records(vehicleId)"
        )

        db.execSQL(
            "CREATE INDEX idx_fuel_filledAt ON fuel_records(filledAt)"
        )


        // TABLE 6: DRIVING SESSIONS ***********************

        db.execSQL(
            """
            CREATE TABLE driving_sessions (
                sessionId INTEGER PRIMARY KEY AUTOINCREMENT,
                vehicleId INTEGER NOT NULL,
                startTime INTEGER NOT NULL,
                endTime INTEGER,
                distanceKm REAL NOT NULL DEFAULT 0,
                durationSeconds INTEGER NOT NULL DEFAULT 0,
                maxSpeedKmh REAL,

                FOREIGN KEY (vehicleId)
                    REFERENCES vehicles(vehicleId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_sessions_vehicleId ON driving_sessions(vehicleId)"
        )

        db.execSQL(
            "CREATE INDEX idx_sessions_startTime ON driving_sessions(startTime)"
        )


        // TABLE 7: MOTION EVENTS **************************

        db.execSQL(
            """
            CREATE TABLE motion_events (
                eventId INTEGER PRIMARY KEY AUTOINCREMENT,
                sessionId INTEGER NOT NULL,
                eventType TEXT NOT NULL,
                acceleration REAL NOT NULL,
                timestamp INTEGER NOT NULL,

                FOREIGN KEY (sessionId)
                    REFERENCES driving_sessions(sessionId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_motion_sessionId ON motion_events(sessionId)"
        )

        db.execSQL(
            "CREATE INDEX idx_motion_timestamp ON motion_events(timestamp)"
        )


        // TABLE 8: DRIVING ROUTE POINTS *******************

        db.execSQL(
            """
            CREATE TABLE driving_route_points (
                pointId INTEGER PRIMARY KEY AUTOINCREMENT,
                sessionId INTEGER NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                timestamp INTEGER NOT NULL,

                FOREIGN KEY (sessionId)
                    REFERENCES driving_sessions(sessionId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_route_sessionId ON driving_route_points(sessionId)"
        )

        db.execSQL(
            "CREATE INDEX idx_route_timestamp ON driving_route_points(timestamp)"
        )


        // TABLE 9: PARKING LOCATIONS **********************

        db.execSQL(
            """
            CREATE TABLE parking_locations (
                parkingId INTEGER PRIMARY KEY AUTOINCREMENT,
                vehicleId INTEGER NOT NULL,
                latitude REAL NOT NULL,
                longitude REAL NOT NULL,
                accuracyMetres REAL,
                savedAt INTEGER NOT NULL,

                FOREIGN KEY (vehicleId)
                    REFERENCES vehicles(vehicleId)
                    ON DELETE CASCADE
            )
            """.trimIndent()
        )

        db.execSQL(
            "CREATE INDEX idx_parking_vehicleId ON parking_locations(vehicleId)"
        )

        db.execSQL(
            "CREATE INDEX idx_parking_savedAt ON parking_locations(savedAt)"
        )
    }

    // Called if the database version changes
    override fun onUpgrade(
        db: SQLiteDatabase,
        oldVersion: Int,
        newVersion: Int
    ) {
        // This is the initial V1 database.
        // Add migration SQL here before changing the version
        // on an installation that contains data.
        throw UnsupportedOperationException(
            "Database upgrade from $oldVersion to $newVersion is not implemented."
        )
    }
}
