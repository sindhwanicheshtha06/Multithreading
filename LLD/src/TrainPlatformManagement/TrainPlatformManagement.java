package TrainPlatformManagement;

import java.util.*;

class Booking {
	private String trainId;
	private int arrivalTime;
	private int departureTime;

	public Booking(String trainId, int arrivalTime, int departureTime) {
		this.trainId = trainId;
		this.arrivalTime = arrivalTime;
		this.departureTime = departureTime;
	}

	public int getArrivalTime() {
		return this.arrivalTime;
	}

	public int getDepartureTime() {
		return this.departureTime;
	}

	public String getTrainId() {
		return this.trainId;
	}
}

class Platform {
	private int platformId;

	public Platform(int platformId) {
		this.platformId = platformId;
	}

	public int getPlatformId() {
		return this.platformId;
	}
}

class PlatformService {
	private List<Platform> platforms;
	private Map<Platform, List<Booking>> bookings;

	public PlatformService() {
		this.platforms = new ArrayList<>();
		this.bookings = new HashMap<>();
	}

	public void addPlatform(Platform platform) {
		this.platforms.add(platform);
	}

	public String assignPlatform(String trainId, int arrivalTime, int waitTime) {
		Platform assignedPlatform = null;
		int minWaitingTime = Integer.MAX_VALUE;
		for (Platform platform : this.platforms) {
			int waitingTime = this.getWaitingTime(arrivalTime, waitTime, platform);
			if (assignedPlatform == null || waitingTime < minWaitingTime
					|| (waitingTime == minWaitingTime && platform.getPlatformId() < assignedPlatform.getPlatformId())) {
				minWaitingTime = waitingTime;
				assignedPlatform = platform;
			}
		}
		if (assignedPlatform == null) {
			return "";
		}
		int effectiveArrivalTime = arrivalTime + minWaitingTime;
		int departureTime = effectiveArrivalTime + waitTime - 1;
		Booking booking = new Booking(trainId, effectiveArrivalTime, departureTime);
		List<Booking> existingBookings = bookings.computeIfAbsent(assignedPlatform, k -> new ArrayList<>());
		existingBookings.add(booking);
		return assignedPlatform.getPlatformId() + "," + minWaitingTime;
	}

	public String getTrainAtPlatform(int platformNumber, int timestamp) {
		for (Platform platform : this.bookings.keySet()) {
			if (platform.getPlatformId() == platformNumber) {
				List<Booking> bookings = this.bookings.get(platform);
				for (Booking booking : bookings) {
					int startTime = booking.getArrivalTime();
					int endTime = booking.getDepartureTime();
					if (timestamp >= startTime && timestamp <= endTime) {
						return booking.getTrainId();
					}
				}
			}
		}
		return "";
	}

	public int getPlatformOfTrain(String trainId, int timestamp) {
		for (Platform platform : this.bookings.keySet()) {
			List<Booking> bookings = this.bookings.get(platform);
			for (Booking booking : bookings) {
				String currTrainId = booking.getTrainId();
				if (!currTrainId.equals(trainId)) {
					continue;
				}
				int startTime = booking.getArrivalTime();
				int endTime = booking.getDepartureTime();
				if (timestamp >= startTime && timestamp <= endTime) {
					return platform.getPlatformId();
				}
			}
		}
		return -1;
	}

	private int getWaitingTime(int arrivalTime, int waitTime, Platform platform) {
		List<Booking> existingBookings = this.bookings.get(platform);
		if (existingBookings == null || existingBookings.isEmpty()) {
			return 0;
		}
		Collections.sort(existingBookings, Comparator.comparingInt(Booking::getArrivalTime));
		int currTime = arrivalTime;
		for (Booking booking : existingBookings) {
			// can fit before this booking
			if (currTime + waitTime - 1 < booking.getArrivalTime()) {
				return currTime - arrivalTime;
			}
			currTime = Math.max(currTime, booking.getDepartureTime() + 1);
		}
		return currTime - arrivalTime;
	}

}

class PlatformController {
	private PlatformService platformService;

	public PlatformController(PlatformService platformService, int noOfPlatforms) {
		this.platformService = platformService;
		this.initializePlatforms(noOfPlatforms);
	}

	private void initializePlatforms(int noOfPlatforms) {
		for (int i = 0; i < noOfPlatforms; i++) {
			this.platformService.addPlatform(new Platform(i));
		}
	}

	public String assignPlatform(String trainId, int arrivalTime, int waitTime) {
		return this.platformService.assignPlatform(trainId, arrivalTime, waitTime);
	}

	public String getTrainAtPlatform(int platformNumber, int timestamp) {
		return this.platformService.getTrainAtPlatform(platformNumber, timestamp);
	}

	public int getPlatformOfTrain(String trainId, int timestamp) {
		return this.platformService.getPlatformOfTrain(trainId, timestamp);
	}
}

public class TrainPlatformManagement {

}
