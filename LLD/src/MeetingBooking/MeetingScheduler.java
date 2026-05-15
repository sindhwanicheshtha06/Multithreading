package MeetingBooking;

import java.util.*;
import java.util.concurrent.locks.*;

class Room {
	private int roomId;

	public Room(int roomId) {
		this.roomId = roomId;
	}

	public int getRoomId() {
		return this.roomId;
	}

	@Override
	public boolean equals(Object otherRoom) {
		if (this == otherRoom) {
			return true;
		}
		if (otherRoom == null || otherRoom.getClass() != this.getClass()) {
			return false;
		}
		Room other = (Room) otherRoom;
		return this.roomId == other.getRoomId();
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.roomId);

	}
}

class Booking {
	private int startTime;
	private int endTime;
	private Room assignedRoom;

	public Booking(int startTime, int endTime, Room assignedRoom) {
		this.startTime = startTime;
		this.endTime = endTime;
		this.assignedRoom = assignedRoom;
	}

	public Room getAssignedRoom() {
		return this.assignedRoom;
	}

	public int getStartTime() {
		return this.startTime;
	}

	public int getEndTime() {
		return this.endTime;
	}

	@Override
	public int hashCode() {
		return Objects.hash(this.startTime, this.endTime, this.assignedRoom);
	}

	@Override
	public boolean equals(Object other) {
		if (this == other) {
			return true;
		}
		if (other == null || other.getClass() != this.getClass()) {
			return false;
		}
		Booking otherBooking = (Booking) other;
		return (this.startTime == otherBooking.startTime && this.endTime == otherBooking.endTime
				&& this.assignedRoom.equals(otherBooking.assignedRoom));
	}
}

class BookingService {
	private TreeSet<Room> rooms;
	private Map<Room, Set<Booking>> bookings;
	private Map<String, Booking> meetings;
	private static BookingService serviceInstance;
	private Map<Room, ReentrantLock> roomLocks;

	private BookingService() {
		List<Room> rooms = List.of(new Room(1), new Room(2), new Room(3), new Room(4), new Room(5));
		this.roomLocks = new HashMap<>();
		this.addRooms(rooms);
		this.bookings = new HashMap<>();
		this.meetings = new HashMap<>();
	}

	public static BookingService getInstance() {
		if (serviceInstance == null) {
			synchronized (BookingService.class) {
				if (serviceInstance == null) {
					serviceInstance = new BookingService();
				}
			}
		}
		return serviceInstance;
	}

	public void addRooms(List<Room> rooms) {
		this.rooms = new TreeSet<>(new Comparator<>() {
			public int compare(Room room1, Room room2) {
				return Integer.compare(room1.getRoomId(), room2.getRoomId());
			}
		});
		this.rooms.addAll(rooms);
		for (Room room : this.rooms) {
			this.roomLocks.put(room, new ReentrantLock());
		}
	}

	public boolean createBooking(int startTime, int endTime, String meetingId) {
		if (startTime > endTime || meetingId == null)
			return false;
		Iterator<Room> roomIterator = this.rooms.iterator();
		while (roomIterator.hasNext()) {
			Room nextRoom = roomIterator.next();
			try {
				this.roomLocks.get(nextRoom).lock();
				boolean isAvailable = this.isRoomAvailable(nextRoom, startTime, endTime);
				if (isAvailable) {
					Booking booking = new Booking(startTime, endTime, nextRoom);
					this.bookRoom(nextRoom, booking);
					this.meetings.put(meetingId, booking);
					return true;
				}
			} finally {
				this.roomLocks.get(nextRoom).unlock();
			}
		}
		return false;
	}

	private void bookRoom(Room room, Booking booking) {
		Set<Booking> bookings = this.bookings.computeIfAbsent(room, k -> new HashSet<>());
		bookings.add(booking);
	}

	public boolean cancelBooking(String meetingId) {
		if (this.meetings.containsKey(meetingId)) {
			Booking booking = this.meetings.get(meetingId);
			Room assignedRoom = booking.getAssignedRoom();
			try {
				this.roomLocks.get(assignedRoom).lock();
				this.bookings.get(assignedRoom).remove(booking);
				this.meetings.remove(meetingId);
				return true;
			} finally {
				this.roomLocks.get(assignedRoom).unlock();
			}
		}
		return false;

	}

	private boolean isRoomAvailable(Room room, int startTime, int endTime) {
		Set<Booking> bookings = this.bookings.get(room);
		if (bookings == null) {
			return true;
		}
		Iterator<Booking> bookingIterator = bookings.iterator();
		while (bookingIterator.hasNext()) {
			Booking nextBooking = bookingIterator.next();
			if (startTime <= nextBooking.getEndTime() && endTime >= nextBooking.getStartTime()) {
				return false;
			}
		}
		return true;
	}
}

class BookingController {
	private BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	public boolean createBooking(int startTime, int endTime, String meetingId) {
		return this.bookingService.createBooking(startTime, endTime, meetingId);
	}

	public boolean cancelMeeting(String meetingId) {
		return this.bookingService.cancelBooking(meetingId);
	}

}

public class MeetingScheduler {

	public static void main(String[] args) {
		BookingService bookingService = BookingService.getInstance();
		BookingController controller = new BookingController(bookingService);
		controller.createBooking(1, 5, null);
	}

}
