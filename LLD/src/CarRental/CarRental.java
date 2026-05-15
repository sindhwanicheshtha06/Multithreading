package CarRental;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentSkipListSet;
import java.util.concurrent.locks.ReentrantLock;

class Car {
	private String licensePlate;
	private int costPerDay;
	private int freeKmsPerDay;
	private int costPerKm;
	private ReentrantLock lock;

	public Car(String licensePlate, int costPerDay, int freeKmsPerDay, int costPerKm) {
		this.licensePlate = licensePlate;
		this.costPerDay = costPerDay;
		this.freeKmsPerDay = freeKmsPerDay;
		this.costPerKm = costPerKm;
		this.lock = new ReentrantLock();
	}

	public int getFreeKmsPerDay() {
		return this.freeKmsPerDay;
	}

	public int getCostPerDay() {
		return this.costPerDay;
	}

	public int getCostPerKm() {
		return this.costPerKm;
	}

	public ReentrantLock getLock() {
		return this.lock;
	}

	@Override
	public boolean equals(Object other) {
		Car otherCar = (Car) other;
		return this.licensePlate.equals(otherCar.licensePlate);
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.licensePlate);
	}
}

class Booking {
	private String licensePlate;
	private String startDate;
	private String endDate;
	private int previousReading;

	public Booking(String licensePlate, String startDate, String endDate, String bookingId) {
		this.licensePlate = licensePlate;
		this.startDate = startDate;
		this.endDate = endDate;
		this.previousReading = 0;
	}

	public void setPreviousReading(int previousReading) {
		this.previousReading = previousReading;
	}

	public String getStartDate() {
		return this.startDate;
	}

	public String getEndDate() {
		return this.endDate;
	}

	public int getPreviousReading() {
		return this.previousReading;
	}

	public String getCarId() {
		return this.licensePlate;
	}

	public void setEndDate(String endDate) {
		this.endDate = endDate;
	}

	public boolean conflictsWith(Booking otherBooking) {

		int currStart = Integer.parseInt(this.startDate.substring(8));
		int currEnd = Integer.parseInt(this.endDate.substring(8));
		int otherStart = Integer.parseInt(otherBooking.startDate.substring(8));
		int otherEnd = Integer.parseInt(otherBooking.endDate.substring(8));
		return !(otherEnd < currStart || otherStart > currEnd);
	}
}

class BookingService {

	private Map<String, Car> availableCars;
	private Map<String, Booking> activeBookings;
	private Map<Car, ConcurrentSkipListSet<Booking>> carBookings;

	public BookingService() {
		this.availableCars = new ConcurrentHashMap<>();
		this.activeBookings = new ConcurrentHashMap<>();
		this.carBookings = new ConcurrentHashMap<>();
	}

	public void addCar(String licensePlate, int costPerDay, int freeKmsPerDay, int costPerKm) {
		this.availableCars.computeIfAbsent(licensePlate,
				k -> new Car(licensePlate, costPerDay, freeKmsPerDay, costPerKm));
	}

	public boolean bookCar(String orderId, String carLicensePlate, String fromDate, String tillDate) {
		Car requiredCar = this.availableCars.get(carLicensePlate);
		if (requiredCar == null) {
			return false;
		}
		Booking booking = new Booking(carLicensePlate, fromDate, tillDate, orderId);
		ReentrantLock lock = requiredCar.getLock();
		lock.lock();
		try {
			if (isCarAvailable(this.availableCars.get(carLicensePlate), fromDate, tillDate, booking)) {
				this.activeBookings.put(orderId, booking);
				this.carBookings
						.computeIfAbsent(requiredCar,
								k -> new ConcurrentSkipListSet<Booking>(Comparator.comparing(Booking::getStartDate)
										.thenComparing(Booking::getEndDate).thenComparing(System::identityHashCode)))
						.add(booking);
				return true;
			}
		} finally {
			lock.unlock();
		}
		return false;
	}

	public void startTrip(String orderId, int odometerReading) {
		Booking booking = this.activeBookings.get(orderId);
		booking.setPreviousReading(odometerReading);
	}

	public int endTrip(String orderId, int finalOdometerReading, String actualEndDate) {
		if (!this.activeBookings.containsKey(orderId)) {
			return 0;
		}
		Booking booking = this.activeBookings.get(orderId);
		String carLicense = booking.getCarId();
		Car car = this.availableCars.get(carLicense);
		String fromDate = booking.getStartDate();
		String endDate = booking.getEndDate();
		int effectiveDays = this.calculateEffectiveDays(fromDate, endDate, actualEndDate);
		int effectiveKms = finalOdometerReading - booking.getPreviousReading();
		int freeAllowance = effectiveDays * car.getFreeKmsPerDay();
		int extraKms = Math.max(effectiveKms - freeAllowance, 0);
		int totalCost = (car.getCostPerDay() * effectiveDays) + (car.getCostPerKm() * extraKms);
		ReentrantLock lock = car.getLock();
		lock.lock();
		try {
			this.activeBookings.remove(orderId);
			this.carBookings.get(car).remove(booking);
		} finally {
			lock.unlock();
		}
		booking.setEndDate(actualEndDate);
		return totalCost;
	}

	private int calculateEffectiveDays(String startDate, String endDate, String effectiveEndDate) {
		int startDateInt = Integer.parseInt(startDate.substring(8));
		int endDateInt = Integer.parseInt(endDate.substring(8));
		int effectiveEndDateInt = Integer.parseInt(effectiveEndDate.substring(8));
		return 1 + Math.max(endDateInt, effectiveEndDateInt) - startDateInt;
	}

	private boolean isCarAvailable(Car car, String fromDate, String tillDate, Booking newBooking) {
		if (!this.carBookings.containsKey(car)) {
			return true;
		}
		ConcurrentSkipListSet<Booking> activeBookings = this.carBookings.get(car);
		Booking prevBooking = activeBookings.floor(newBooking);
		Booking nextBooking = activeBookings.ceiling(newBooking);
		if (prevBooking != null && prevBooking.conflictsWith(newBooking)) {
			return false;
		}
		if (nextBooking != null && nextBooking.conflictsWith(newBooking)) {
			return false;
		}
		return true;
	}
}

class BookingController {
	private BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	public void addCar(String licensePlate, int costPerDay, int freeKmsPerDay, int costPerKm) {
		this.bookingService.addCar(licensePlate, costPerDay, freeKmsPerDay, costPerKm);
	}

	public boolean bookCar(String orderId, String carLicensePlate, String fromDate, String tillDate) {
		return this.bookingService.bookCar(orderId, carLicensePlate, fromDate, tillDate);
	}

	public void startTrip(String orderId, int odometerReading) {
		this.bookingService.startTrip(orderId, odometerReading);
	}

	public int endTrip(String orderId, int finalOdometerReading, String endDate) {
		return this.bookingService.endTrip(orderId, finalOdometerReading, endDate);
	}

}

public class CarRental {

	public static void main(String[] args) {
		BookingController controller = new BookingController(new BookingService());
		controller.addCar("KA01AB1234", 1200, 100, 10);
		System.out.println(controller.bookCar("ORD-1", "KA01AB1234", "2025-08-28", "2025-08-30"));
		controller.startTrip("ORD-1", 5000);
		System.out.println(controller.endTrip("ORD-1", 5250, "2025-08-29"));
		controller.addCar("DL09CD4321", 1500, 120, 8);
		System.out.println(controller.bookCar("ORD-2", "DL09CD4321", "2025-09-01", "2025-09-02"));
		controller.startTrip("ORD-2", 20000);
		System.out.println(controller.endTrip("ORD-2", 20550, "2025-09-04"));
		controller.addCar("MH12EF9999", 1000, 80, 12);
		System.out.println(controller.bookCar("ORD-3", "MH12EF9999", "2025-08-10", "2025-08-12"));
		System.out.println(controller.bookCar("ORD-4", "MH12EF9999", "2025-08-12", "2025-08-15"));
	}
}
