package MovieTicketBooking;

import java.util.*;

class Cinema {

	private int cinemaId;
	private List<Screen> screens;
	private Integer cityId;

	public Cinema(int cinemaId, int cityId) {
		this.cinemaId = cinemaId;
		this.screens = new ArrayList<>();
		this.cityId = cityId;
	}

	public void addScreen(Screen screen) {
		this.screens.add(screen);
	}

	public Screen getScreen(int screenIdx) {
		return this.screens.get(screenIdx);
	}

	public int getCinemaId() {
		return this.cinemaId;
	}

	public int getCityId() {
		return this.cityId;
	}

	public List<Screen> getScreens() {
		return this.screens;
	}
}

class Screen {

	private int rows;
	private int cols;
	private List<Show> shows;

	public Screen(int rows, int cols) {
		this.rows = rows;
		this.cols = cols;
		this.shows = new ArrayList<>();
	}

	public List<Show> getShows() {
		return this.shows;
	}

	public int getRows() {
		return this.rows;
	}

	public int getCols() {
		return this.cols;
	}

	public void addShow(Show show) {
		this.shows.add(show);
	}
}

class Show {
	private int showId;
	private long startTime;
	private long endTime;
	private int movieId;
	private Seat[][] seats;

	public Show(int showId, long startTime, long endTime, int movieId, int rows, int cols) {
		this.showId = showId;
		this.startTime = startTime;
		this.endTime = endTime;
		this.movieId = movieId;
		this.seats = new Seat[rows][cols];
		this.initializeSeats();

	}

	public void initializeSeats() {
		for (int i = 0; i < seats.length; i++) {
			for (int j = 0; j < seats[0].length; j++) {
				this.seats[i][j] = new Seat(i, j);
			}
		}
	}

	public Seat[][] getSeats() {
		return this.seats;
	}

	public int getMovieId() {
		return this.movieId;
	}

	public int getShowId() {
		return this.showId;
	}

	public long getStartTime() {
		return this.startTime;
	}

	public long getEndTime() {
		return this.endTime;
	}
}

class Seat {
	private boolean isBooked;
	private int rowIdx;
	private int colIdx;

	public Seat(int rowIdx, int colIdx) {
		this.rowIdx = rowIdx;
		this.colIdx = colIdx;
		this.isBooked = false;
	}

	public boolean isBooked() {
		return this.isBooked == true;
	}

	public void setBookingStatus(boolean isBooked) {
		this.isBooked = isBooked;
	}

	public int getRowIdx() {
		return this.rowIdx;
	}

	public int getColIdx() {
		return this.colIdx;
	}

}

class Ticket {
	private String ticketId;
	private List<Seat> seats;

	public Ticket(String ticketId, List<Seat> seats) {
		this.ticketId = ticketId;
		this.seats = seats;
	}

	public void releaseSeats() {
		for (Seat seat : this.seats) {
			seat.setBookingStatus(false);
		}
	}
}

class BookingService {
	private Map<Integer, Cinema> cinemas;
	private Map<Integer, Show> shows;
	private Map<String, Ticket> activeTickets;

	public BookingService() {
		this.cinemas = new HashMap<>();
		this.shows = new HashMap<>();
		this.activeTickets = new HashMap<>();
	}

	public void addCinema(int cinemaId, int cityId, int screenCount, int screenRow, int screenCol) {
		Cinema cinema = new Cinema(cinemaId, cityId);
		this.cinemas.put(cinemaId, cinema);
		for (int i = 0; i < screenCount; i++) {
			cinema.addScreen(new Screen(screenRow, screenCol));
		}
	}

	public void addShow(int showId, int movieId, int cinemaId, int screenIndex, long startTime, long endTime) {
		Cinema cinema = this.cinemas.get(cinemaId);
		Screen screen = cinema.getScreen(screenIndex);
		Show show = new Show(showId, startTime, endTime, movieId, screen.getRows(), screen.getCols());
		screen.addShow(show);
		this.shows.put(showId, show);
	}

	private void tryBookingContinousSeats(List<Seat> bookedSeats, int ticketsCount, Seat[][] seats) {
		if (ticketsCount > seats[0].length) {
			return;
		}
		int selectedRow = -1, start = -1, end = -1;
		for (int row = 0; row < seats.length; row++) {
			int j = 0;
			start = -1;
			end = -1;
			while (j < seats[row].length) {
				if (!seats[row][j].isBooked()) {
					if (start == -1) {
						start = j;
					}
					end = j;
					if (end - start + 1 == ticketsCount) {
						selectedRow = row;
						break;
					}

				} else {
					start = -1;
					end = -1;
				}
				j++;

			}
			if (selectedRow != -1) {
				break;
			}
		}
		if (selectedRow != -1) {
			for (int i = start; i <= end; i++) {
				bookedSeats.add(seats[selectedRow][i]);
				seats[selectedRow][i].setBookingStatus(true);
			}
		}
	}

	private void tryBookingScatteredSeats(List<Seat> bookedSeats, int ticketsCount, Seat[][] seats) {
		for (int i = 0; i < seats.length; i++) {
			for (int j = 0; j < seats[0].length; j++) {
				Seat seat = seats[i][j];
				if (!seat.isBooked()) {
					seat.setBookingStatus(true);
					bookedSeats.add(seat);
				}
				if (bookedSeats.size() == ticketsCount) {
					return;
				}
			}
		}
	}

	public List<String> bookTicket(String ticketId, int showId, int ticketsCount) {
		Show show = this.shows.get(showId);
		Seat[][] seats = show.getSeats();
		List<Seat> bookedSeats = new ArrayList<>();
		this.tryBookingContinousSeats(bookedSeats, ticketsCount, seats);
		if (bookedSeats.size() == 0) {
			this.tryBookingScatteredSeats(bookedSeats, ticketsCount, seats);
		}
		if (bookedSeats.size() < ticketsCount) {
			for (Seat seat : bookedSeats) {
				seat.setBookingStatus(false);
			}
			return new ArrayList<>();
		}
		Ticket ticket = new Ticket(ticketId, bookedSeats);
		List<String> result = new ArrayList<>();
		for (Seat seat : bookedSeats) {
			result.add(seat.getRowIdx() + "-" + seat.getColIdx());
		}
		this.activeTickets.put(ticketId, ticket);
		return result;
	}

	public boolean cancelTicket(String ticketId) {
		Ticket ticket = this.activeTickets.get(ticketId);
		if (ticket == null) {
			return false;
		}
		ticket.releaseSeats();
		this.activeTickets.remove(ticketId);
		return true;
	}

	public int getFreeSeatsCount(int showId) {
		Show show = this.shows.get(showId);
		Seat[][] seats = show.getSeats();
		int freeSeats = 0;
		for (int i = 0; i < seats.length; i++) {
			for (int j = 0; j < seats[0].length; j++) {
				if (!seats[i][j].isBooked()) {
					freeSeats++;
				}
			}
		}
		return freeSeats;
	}

	public List<Integer> listCinemas(int movieId, int cityId) {
		Set<Integer> cinemas = new HashSet<>();
		for (Cinema cinema : this.cinemas.values()) {
			if (cinema.getCityId() == cityId) {
				for (Screen screen : cinema.getScreens()) {
					for (Show show : screen.getShows()) {
						if (show.getMovieId() == movieId) {
							cinemas.add(cinema.getCinemaId());
						}
					}
				}
			}
		}
		List<Integer> cinemaList = new ArrayList<>(cinemas);
		Collections.sort(cinemaList);
		return cinemaList;
	}

	public List<Integer> listShows(int movieId, int cinemaId) {
		List<Show> shows = new ArrayList<>();
		for (Cinema cinema : this.cinemas.values()) {
			if (cinema.getCinemaId() != cinemaId) {
				continue;
			}
			for (Screen screen : cinema.getScreens()) {
				for (Show show : screen.getShows()) {
					if (show.getMovieId() == movieId) {
						shows.add(show);
					}
				}
			}
		}
		Collections.sort(shows, new Comparator<>() {
			public int compare(Show show1, Show show2) {
				if (show1.getStartTime() == show2.getStartTime()) {
					return Integer.compare(show1.getShowId(), show2.getShowId());
				}
				return Long.compare(show2.getStartTime(), show1.getStartTime());
			}
		});
		List<Integer> showIds = new ArrayList<>();
		for (Show show : shows) {
			showIds.add(show.getShowId());
		}
		return showIds;

	}
}

class BookingController {
	private BookingService bookingService;

	public BookingController(BookingService bookingService) {
		this.bookingService = bookingService;
	}

	public void addCinema(int cinemaId, int cityId, int screenCount, int screenRow, int screenCol) {
		this.bookingService.addCinema(cinemaId, cityId, screenCount, screenRow, screenCol);
	}

	public void addShow(int showId, int movieId, int cinemaId, int screenIndex, long startTime, long endTime) {
		this.bookingService.addShow(showId, movieId, cinemaId, screenIndex, startTime, endTime);
	}

	public List<String> bookTicket(String ticketId, int showId, int ticketsCount) {
		return this.bookingService.bookTicket(ticketId, showId, ticketsCount);
	}

	public boolean cancelTicket(String ticketId) {
		return this.bookingService.cancelTicket(ticketId);
	}

	public int getFreeSeatsCount(int showId) {
		return this.bookingService.getFreeSeatsCount(showId);
	}

	public List<Integer> listCinemas(int movieId, int cityId) {
		return this.bookingService.listCinemas(movieId, cityId);
	}

	public List<Integer> listShows(int movieId, int cinemaId) {
		return this.bookingService.listShows(movieId, cinemaId);
	}

}

public class BookMyShow {

}
