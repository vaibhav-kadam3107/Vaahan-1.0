package com.example.data

import android.content.Context
import kotlinx.coroutines.flow.Flow

class RideRepository(private val context: Context) {
    private val database = RideDatabase.getDatabase(context)
    private val dao = database.rideDao()

    val allRides: Flow<List<RideEntity>> = dao.getAllRides()
    val allParkingSpots: Flow<List<ParkingSpot>> = dao.getAllParkingSpots()
    val allServiceItems: Flow<List<ServiceItem>> = dao.getAllServiceItems()
    val allFuelEntries: Flow<List<FuelEntry>> = dao.getAllFuelEntries()

    suspend fun insertRide(ride: RideEntity): Long {
        return dao.insertRide(ride)
    }

    suspend fun updateRide(ride: RideEntity) {
        dao.updateRide(ride)
    }

    suspend fun getRideById(id: Long): RideEntity? {
        return dao.getRideById(id)
    }

    suspend fun deleteRide(id: Long) {
        dao.deletePointsForRide(id)
        dao.deleteRide(id)
    }

    suspend fun insertPoint(point: RidePointEntity) {
        dao.insertPoint(point)
    }

    suspend fun getPointsForRide(rideId: Long): List<RidePointEntity> {
        return dao.getPointsForRide(rideId)
    }

    suspend fun insertParkingSpot(spot: ParkingSpot): Long {
        return dao.insertParkingSpot(spot)
    }

    suspend fun deleteParkingSpot(id: Long) {
        dao.deleteParkingSpot(id)
    }

    suspend fun trimParkingSpots() {
        dao.trimParkingSpots()
    }

    suspend fun insertServiceItem(item: ServiceItem): Long {
        return dao.insertServiceItem(item)
    }

    suspend fun updateServiceItem(item: ServiceItem) {
        dao.updateServiceItem(item)
    }

    suspend fun deleteServiceItem(id: Long) {
        dao.deleteServiceItem(id)
    }

    suspend fun insertFuelEntry(entry: FuelEntry): Long {
        return dao.insertFuelEntry(entry)
    }

    suspend fun updateFuelEntry(entry: FuelEntry) {
        dao.updateFuelEntry(entry)
    }

    suspend fun deleteFuelEntry(id: Long) {
        dao.deleteFuelEntry(id)
    }
}
