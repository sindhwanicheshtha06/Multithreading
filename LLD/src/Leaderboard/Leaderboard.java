package Leaderboard;

import java.util.*;
import java.util.concurrent.atomic.*;
import java.util.concurrent.locks.ReentrantLock;
import java.util.concurrent.*;

/*
 * Strategy - Ranking Logic
 * Observer - Notification
 */

class User {
	private String userId;
	private volatile int totalScore;
	private ReentrantLock lock;

	public User(String userId) {
		this.userId = userId;
		this.totalScore = 0;
		this.lock = new ReentrantLock();
	}

	public int getTotalScore() {
		return this.totalScore;
	}

	public void addScore(int score) {
		this.totalScore += score;
	}

	public String getUserId() {
		return this.userId;
	}

	public ReentrantLock getLock() {
		return this.lock;
	}
}

class Player {
	private String playerId;
	private AtomicInteger score;
	private List<String> teams;

	public Player(String playerId) {
		this.playerId = playerId;
		this.score = new AtomicInteger(0);
		this.teams = new CopyOnWriteArrayList<>();
	}

	public void addScore(int score) {
		this.score.addAndGet(score);
	}

	public int getCurrScore() {
		return this.score.get();
	}

	public void addTeam(String teamId) {
		this.teams.add(teamId);
	}

	public List<String> getTeams() {
		return Collections.unmodifiableList(this.teams);
	}
}

class LeaderBoardService {
	private Map<String, User> allUsers;
	private Map<String, Player> allPlayers;
	private ConcurrentSkipListSet<User> ranking;

	public LeaderBoardService() {
		this.allUsers = new ConcurrentHashMap<>();
		this.allPlayers = new ConcurrentHashMap<>();
		this.ranking = new ConcurrentSkipListSet<>(
				Comparator.comparingInt(User::getTotalScore).reversed().thenComparing(User::getUserId));
	}

	public void addUser(String userId, List<String> playerIds) {
		User newUser = new User(userId);
		User existing = this.allUsers.putIfAbsent(userId, newUser);
		if (existing != null) {
			return;
		}
		for (String playerId : playerIds) {
			Player player = this.allPlayers.computeIfAbsent(playerId, k -> new Player(playerId));
			newUser.addScore(player.getCurrScore());
			player.addTeam(userId);
		}
		this.ranking.add(newUser);
	}

	public void addScore(String playerId, int score) {
		Player player = this.allPlayers.get(playerId);
		if (player == null) {
			return;
		}
		player.addScore(score);
		for (String team : player.getTeams()) {
			User user = this.allUsers.get(team);
			ReentrantLock userLock = user.getLock();
			userLock.lock();
			try {
				// Not strong snapshot consistency
				this.ranking.remove(user);
				user.addScore(score);
				this.ranking.add(user);
			} finally {
				userLock.unlock();
			}
		}
	}

	public List<String> getTopK(int k) {
		List<String> topK = new ArrayList<>();
		for (User user : ranking) {
			topK.add(user.getUserId());
			if (topK.size() >= k) {
				break;
			}
		}
		return topK;
	}
}

class LeaderBoardController {
	private LeaderBoardService service;

	public LeaderBoardController() {
		this.service = new LeaderBoardService();
	}

	public void addUser(String userId, List<String> playerIds) {
		this.service.addUser(userId, playerIds);
	}

	public void addScore(String playerId, int score) {
		this.service.addScore(playerId, score);
	}

	public List<String> getTopK(int k) {
		return this.service.getTopK(k);
	}
}

public class Leaderboard {
	public static void main(String[] args) {
		LeaderBoardController controller = new LeaderBoardController();
		controller.addUser("uA", List.of("P1", "P2"));
		controller.addUser("uB", List.of("P2"));
		System.out.println(controller.getTopK(2));
		controller.addScore("P2", 10);
		System.out.println(controller.getTopK(2));
		controller.addScore("P1", 3);
		System.out.println(controller.getTopK(1));
		controller.addScore("P2", -5);
		System.out.println(controller.getTopK(5));
	}
}
