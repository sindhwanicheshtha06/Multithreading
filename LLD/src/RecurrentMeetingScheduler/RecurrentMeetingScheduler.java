package RecurrentMeetingScheduler;

import java.util.*;

class Booking {
	private String bookingId;
	private int employeeId;
	private int roomId;
	private List<int[]> intervals;

	public Booking(String bookingId, int employeeId, int roomId, int startTime, int duration, int repeatAfter) {
		this.bookingId = bookingId;
		this.employeeId = employeeId;
		this.roomId = roomId;
		this.intervals = new ArrayList<>();
		this.initializeIntervals(startTime, duration, repeatAfter);
	}

	private void initializeIntervals(int startTime, int duration, int repeatAfter) {
		for (int i = 0; i < 20; i++) {
			int start = startTime + repeatAfter * i;
			int end = start + duration;
			intervals.add(new int[] { start, end });
		}
	}

	public boolean hasOverlappingInterval(int[] interval) {
		return true;
	}

	public boolean conflictsWith(Booking otherBooking) {
		return true;
	}

	public int getEmployeeId() {
		return this.employeeId;
	}

	public int getRoomId() {
		return this.roomId;
	}
}

class SchedulingService {
	private List<Integer> rooms;
	private List<Integer> employees;
	private Map<Integer, Set<Booking>> roomBookings;
	private Map<Integer, Set<Booking>> employeeBookings;
	private Map<String, Booking> activeBookings;

	public SchedulingService() {
		this.rooms = new ArrayList<>();
		this.employees = new ArrayList<>();
		this.roomBookings = new HashMap<>();
		this.employeeBookings = new HashMap<>();
		this.activeBookings = new HashMap<>();
	}

	public void addRoom(int roomId) {
		this.rooms.add(roomId);
	}

	public void addEmployee(int employeeId) {
		this.employees.add(employeeId);
	}

	public boolean bookRoom(String bookingId, int employeeId, int roomId, int startTime, int duration,
			int repeatDuration) {
		Set<Booking> existingBookings = this.roomBookings.computeIfAbsent(roomId, k -> new HashSet<>());
		Iterator<Booking> bookingItr = existingBookings.iterator();
		Booking newBooking = new Booking(bookingId, employeeId, roomId, startTime, duration, repeatDuration);
		while (bookingItr.hasNext()) {
			Booking currBooking = bookingItr.next();
			if (currBooking.conflictsWith(newBooking)) {
				return false;
			}
		}
		this.activeBookings.put(bookingId, newBooking);
		this.roomBookings.get(roomId).add(newBooking);
		this.employeeBookings.get(employeeId).add(newBooking);
		return true;
	}

	public List<Integer> getAvailableRooms(int startTime, int endTime) {
		List<Integer> availableRooms = new ArrayList<>();
		for (Integer roomId : this.rooms) {
			Set<Booking> bookings = this.roomBookings.get(roomId);
			Iterator<Booking> bookingItr = bookings.iterator();
			boolean hasOverlap = false;
			while (bookingItr.hasNext()) {
				Booking currBooking = bookingItr.next();
				if (currBooking.hasOverlappingInterval(new int[] { startTime, endTime })) {
					hasOverlap = true;
					break;
				}
			}
			if (!hasOverlap) {
				availableRooms.add(roomId);
			}
		}
		return availableRooms;
	}

	public boolean cancelBooking(String bookingId) {
		Booking booking = this.activeBookings.get(bookingId);
		this.activeBookings.remove(bookingId);
		int roomId = booking.getRoomId();
		int employeeId = booking.getEmployeeId();
		this.roomBookings.remove(roomId);
		this.employeeBookings.remove(employeeId);
		return true;
	}

	public List<String> listBookingsForRoom(int roomId, int n) {
		List<String> roomBookings = new ArrayList<>();
		Set<Booking> bookings = this.roomBookings.get(roomId);
		return roomBookings;
	}

	public List<String> listBookingsForEmployee(int employeeId, int n) {
		List<String> employeeBookings = new ArrayList<>();
		return employeeBookings;
	}
}

class MeetingScheduler {
	private SchedulingService schedulingService;
	private int roomCount;
	private int employeeCount;

	public MeetingScheduler(int employeeCount, int roomsCount) {
		this.roomCount = roomsCount;
		this.employeeCount = employeeCount;
		this.schedulingService = new SchedulingService();
		this.initializeEmployees();
		this.initializeRooms();

	}

	public boolean bookRoom(String bookingId, int employeeId, int roomId, int startTime, int duration,
			int repeatDuration) {
		return this.schedulingService.bookRoom(bookingId, employeeId, roomId, startTime, duration, repeatDuration);
	}

	public List<Integer> getAvailableRooms(int startTime, int endTime) {
		List<Integer> availableRooms = new ArrayList<>();
		return availableRooms;
	}

	public boolean cancelBooking(String bookingId) {
		return this.schedulingService.cancelBooking(bookingId);
	}

	public List<String> listBookingsForRoom(int roomId, int n) {
		return this.schedulingService.listBookingsForRoom(roomId, n);
	}

	public List<String> listBookingsForEmployee(int employeeId, int n) {
		return this.schedulingService.listBookingsForEmployee(employeeId, n);
	}

	private void initializeRooms() {
		for (int i = 0; i < this.roomCount; i++) {
			this.schedulingService.addRoom(i);
		}
	}

	private void initializeEmployees() {
		for (int i = 0; i < this.employeeCount; i++) {
			this.schedulingService.addEmployee(i);
		}
	}
}

public class RecurrentMeetingScheduler {

}
