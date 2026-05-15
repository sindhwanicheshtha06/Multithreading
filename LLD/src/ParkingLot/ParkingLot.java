package ParkingLot;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.*;

/*
 * Design Patterns
 * Factory pattern for vehicle creation
 * Strategy pattern for finding available spot;
 * Command Pattern for park, unpark commands
 * Observer Pattern for notification/monitoring
 * State pattern
 * Repository pattern
 * Template pattern
 */

enum VehicleType {
	Two_wheeler, Four_wheeler
}

enum SpotStatus {
	Vacant, Occupied
}

interface IParkingStrategy {
	ParkingSpot getNextAvailableParkingSpot(VehicleType type, ParkingSpot[][][] parkingSpots);
}

class LowestIdxParkingStrategy implements IParkingStrategy {

	@Override
	public ParkingSpot getNextAvailableParkingSpot(VehicleType type, ParkingSpot[][][] parkingSpots) {
		for (int i = 0; i < parkingSpots.length; i++) {
			for (int j = 0; j < parkingSpots[0].length; j++) {
				for (int k = 0; k < parkingSpots[0][0].length; k++) {
					ParkingSpot spot = parkingSpots[i][j][k];
					if (spot != null && spot.getType() == type) {
						if (spot.tryOccupy() == true) {
							return spot;
						}
					}
				}
			}
		}
		return null;
	}
}

class MaxVacantParkingStrategy implements IParkingStrategy {

	@Override
	public ParkingSpot getNextAvailableParkingSpot(VehicleType type, ParkingSpot[][][] parkingSpots) {
		int floorIdx = 0;
		int maxVacantSpots = 0;
		for (int i = 0; i < parkingSpots.length; i++) {
			int vacantSpots = this.getFreeSpotsCount(parkingSpots, i, type);
			if (vacantSpots > maxVacantSpots) {
				floorIdx = i;
				maxVacantSpots = vacantSpots;
			}
		}
		if (maxVacantSpots == 0) {
			return null;
		}
		for (int i = 0; i < parkingSpots[floorIdx].length; i++) {
			for (int j = 0; j < parkingSpots[floorIdx][0].length; j++) {
				ParkingSpot spot = parkingSpots[floorIdx][i][j];
				if (spot != null && spot.getType() == type) {
					if (spot.tryOccupy() == true) {
						return spot;
					}
				}
			}
		}
		return null;
	}

	private int getFreeSpotsCount(ParkingSpot[][][] parkingSpots, int floorIdx, VehicleType type) {
		int freeSpotsCount = 0;
		for (int i = 0; i < parkingSpots[floorIdx].length; i++) {
			for (int j = 0; j < parkingSpots[floorIdx][0].length; j++) {
				ParkingSpot spot = parkingSpots[floorIdx][i][j];
				if (spot != null && spot.getStatus() == SpotStatus.Vacant && spot.getType() == type) {
					freeSpotsCount++;
				}
			}
		}
		return freeSpotsCount;
	}
}

class Vehicle {
	private VehicleType type;
	private String vehicleId;

	public Vehicle(VehicleType type, String vehicleId) {
		this.type = type;
		this.vehicleId = vehicleId;
	}

	public VehicleType getType() {
		return this.type;
	}

	public String getVehicleId() {
		return this.vehicleId;
	}
}

class ParkingLotController {

	private ParkingService parkingService;

	public ParkingLotController(ParkingService parkingService) {
		this.parkingService = parkingService;
	}

	public void init(int[][][] parkingSpots) {
		this.parkingService.init(parkingSpots);
	}

	public String park(int vehicleType, String vehicleNumber, String ticketId, int parkingStrategy) {
		Vehicle vehicle = new Vehicle(vehicleType == 2 ? VehicleType.Two_wheeler : VehicleType.Four_wheeler,
				vehicleNumber);
		return this.parkingService.parkVehicle(vehicle, ticketId, parkingStrategy);
	}

	public boolean removeVehicle(String spotId) {
		return this.parkingService.unparkVehicle(spotId);
	}

	public String searchVehicle(String query) {
		return this.parkingService.searchVehicle(query);
	}

	public int getFreeSpotsCount(int floor, int vehicleType) {
		return this.parkingService.getFreeSpotsCount(floor,
				vehicleType == 2 ? VehicleType.Two_wheeler : VehicleType.Four_wheeler);
	}
}

class ParkingService {
	private ParkingSpot[][][] parkingSpots;
	private Map<String, ParkingTicket> activeTickets;
	private Map<Integer, IParkingStrategy> parkingStrategyMap;

	public ParkingService() {
		this.activeTickets = new ConcurrentHashMap<>();
		this.parkingStrategyMap = new HashMap<>();
		this.parkingStrategyMap.put(0, new LowestIdxParkingStrategy());
		this.parkingStrategyMap.put(1, new MaxVacantParkingStrategy());
	}

	public void init(int[][][] parkingSpots) {
		int floors = parkingSpots.length;
		int rows = parkingSpots[0].length;
		int cols = parkingSpots[0][0].length;
		this.parkingSpots = new ParkingSpot[floors][rows][cols];
		for (int i = 0; i < floors; i++) {
			for (int j = 0; j < parkingSpots[0].length; j++) {
				for (int k = 0; k < parkingSpots[0][0].length; k++) {
					VehicleType type;
					if (parkingSpots[i][j][k] == 2) {
						type = VehicleType.Two_wheeler;
					} else if (parkingSpots[i][j][k] == 4) {
						type = VehicleType.Four_wheeler;
					} else {
						continue;
					}
					this.parkingSpots[i][j][k] = new ParkingSpot(i, j, k, type);
				}
			}
		}
	}

	public String parkVehicle(Vehicle vehicle, String ticketId, int parkingStrategy) {
		IParkingStrategy parkingStrategeyClass = this.parkingStrategyMap.get(parkingStrategy);
		ParkingSpot parkingSpot = parkingStrategeyClass.getNextAvailableParkingSpot(vehicle.getType(),
				this.parkingSpots);
		if (parkingSpot == null) {
			return "";
		}
		ParkingTicket ticket = new ParkingTicket(ticketId, parkingSpot, vehicle);
		this.activeTickets.put(ticketId, ticket);
		return parkingSpot.getSpotId();
	}

	public boolean unparkVehicle(String spotId) {
		for (ParkingTicket ticket : this.activeTickets.values()) {
			if (ticket.getParkingSpot().getSpotId().equals(spotId)) {
				try {
					ticket.getParkingSpot().getLock().lock();
					this.activeTickets.remove(ticket.getTicketId());
					ticket.getParkingSpot().setStatus(SpotStatus.Vacant);
					return true;
				} finally {
					ticket.getParkingSpot().getLock().unlock();
				}
			}
		}
		return false;
	}

	public String searchVehicle(String query) {
		ParkingTicket ticket = this.activeTickets.get(query);
		if (ticket != null) {
			ParkingSpot spot = ticket.getParkingSpot();
			return spot.getSpotId();
		}
		for (ParkingTicket ticketItr : this.activeTickets.values()) {
			if (ticketItr.getVehicle().getVehicleId().equals(query)) {
				return ticketItr.getParkingSpot().getSpotId();
			}
		}
		return "";
	}

	public int getFreeSpotsCount(int floor, VehicleType vehicleType) {
		int freeSpotsCount = 0;
		for (int i = 0; i < this.parkingSpots[floor].length; i++) {
			for (int j = 0; j < this.parkingSpots[floor][0].length; j++) {
				ParkingSpot spot = this.parkingSpots[floor][i][j];
				if (spot != null && spot.getStatus() == SpotStatus.Vacant && spot.getType() == vehicleType) {
					freeSpotsCount++;
				}
			}
		}
		return freeSpotsCount;
	}
}

class ParkingSpot {
	private VehicleType type;
	private String spotId;
	private SpotStatus status;
	private ReentrantLock lock;

	public ParkingSpot(int floor, int row, int column, VehicleType type) {
		this.type = type;
		this.spotId = floor + "-" + row + "-" + column;
		this.status = SpotStatus.Vacant;
		this.lock = new ReentrantLock();
	}

	public void setStatus(SpotStatus status) {
		this.status = status;
	}

	public String getSpotId() {
		return this.spotId;
	}

	public VehicleType getType() {
		return this.type;
	}

	public SpotStatus getStatus() {
		return this.status;
	}

	public ReentrantLock getLock() {
		return this.lock;
	}

	public boolean tryOccupy() {
		try {
			this.lock.lock();
			if (this.getStatus() == SpotStatus.Vacant) {
				this.setStatus(SpotStatus.Occupied);
				return true;
			}
		} finally {
			this.lock.unlock();
		}
		return false;
	}

}

class ParkingTicket {
	private String ticketId;
	private ParkingSpot parkingSpot;
	private Vehicle vehicle;

	public ParkingTicket(String ticketId, ParkingSpot spot, Vehicle vehicle) {
		this.ticketId = ticketId;
		this.parkingSpot = spot;
		this.vehicle = vehicle;
	}

	public ParkingSpot getParkingSpot() {
		return this.parkingSpot;
	}

	public String getTicketId() {
		return this.ticketId;
	}

	public Vehicle getVehicle() {
		return this.vehicle;
	}

}

public class ParkingLot {

}
