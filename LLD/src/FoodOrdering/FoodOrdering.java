package FoodOrdering;

import java.util.*;

class Rating {
	private int count;
	private double sum;

	public Rating() {
		this.count = 0;
		this.sum = 0;
	}

	public double getAverageRating() {
		if (this.count == 0) {
			return 0.0;
		}
		double avgRating = this.sum / this.count;
		return (double) ((int) ((avgRating + 0.05) * 10)) / 10.0;
	}

	public void addRating(int rating) {
		this.sum += rating;
		this.count++;
	}
}

class Restaurant {

	private Rating rating;
	private Map<String, Rating> foodItemRatings;
	private String restaurantId;

	public Restaurant(String restaurantId) {
		this.rating = new Rating();
		this.restaurantId = restaurantId;
		this.foodItemRatings = new HashMap<>();
	}

	public void addOverallRating(int rating) {
		this.rating.addRating(rating);
	}

	public void addFoodItemRating(String foodItem, int rating) {
		Rating foodItemRating = this.foodItemRatings.computeIfAbsent(foodItem, k -> new Rating());
		foodItemRating.addRating(rating);
	}

	public Rating getFoodItemRating(String foodItem) {
		if (!this.foodItemRatings.containsKey(foodItem)) {
			return new Rating();
		}
		return this.foodItemRatings.get(foodItem);
	}

	public String getRestaurantId() {
		return this.restaurantId;
	}

	public Rating getOverallRating() {
		return this.rating;
	}
}

class Order {
	private String orderId;
	private String foodItem;
	private Restaurant restaurant;

	public Order(String orderId, String foodItem, Restaurant restaurant) {
		this.orderId = orderId;
		this.foodItem = foodItem;
		this.restaurant = restaurant;
	}

	public void rateOrder(int rating) {
		this.restaurant.addOverallRating(rating);
		this.restaurant.addFoodItemRating(foodItem, rating);
	}
}

class OrderingService {
	private Map<String, Order> orders;
	private Map<String, Restaurant> restaurants;

	public OrderingService() {
		this.orders = new HashMap<>();
		this.restaurants = new HashMap<>();
	}

	public void orderFood(String orderId, String restaurantId, String foodItemId) {
		Restaurant restaurant = this.restaurants.computeIfAbsent(restaurantId, k -> new Restaurant(restaurantId));
		Order order = new Order(orderId, foodItemId, restaurant);
		this.orders.put(orderId, order);
	}

	public void rateOrder(String orderId, int rating) {
		this.orders.get(orderId).rateOrder(rating);
	}

	public List<String> getTopRestaurantsByFood(String foodItemId) {
		Collection<Restaurant> unorderedRestauants = this.restaurants.values();
		List<Restaurant> unorderedRestaurantList = new ArrayList<>(unorderedRestauants);
		Collections.sort(unorderedRestaurantList, new Comparator<Restaurant>() {
			public int compare(Restaurant restaurant1, Restaurant restaurant2) {
				Rating rating1 = restaurant1.getFoodItemRating(foodItemId);
				Rating rating2 = restaurant2.getFoodItemRating(foodItemId);
				if (rating1.getAverageRating() == rating2.getAverageRating()) {
					return restaurant1.getRestaurantId().compareTo(restaurant2.getRestaurantId());
				}
				return Double.compare(rating2.getAverageRating(), rating1.getAverageRating());
			}
		});
		List<String> orderedRestaurants = new ArrayList<>();
		for (Restaurant restaurant : unorderedRestaurantList) {
			orderedRestaurants.add(restaurant.getRestaurantId());
			if (orderedRestaurants.size() == 20) {
				break;
			}
		}
		return orderedRestaurants;
	}

	public List<String> getTopRatedRestaurants() {
		Collection<Restaurant> unorderedRestauants = this.restaurants.values();
		List<Restaurant> unorderedRestaurantList = new ArrayList<>(unorderedRestauants);
		Collections.sort(unorderedRestaurantList, new Comparator<Restaurant>() {
			public int compare(Restaurant restaurant1, Restaurant restaurant2) {
				Rating rating1 = restaurant1.getOverallRating();
				Rating rating2 = restaurant2.getOverallRating();
				if (rating1.getAverageRating() == rating2.getAverageRating()) {
					return restaurant1.getRestaurantId().compareTo(restaurant2.getRestaurantId());
				}
				return Double.compare(rating2.getAverageRating(), rating1.getAverageRating());
			}
		});
		List<String> orderedRestaurants = new ArrayList<>();
		for (Restaurant restaurant : unorderedRestaurantList) {
			orderedRestaurants.add(restaurant.getRestaurantId());
			if (orderedRestaurants.size() == 20) {
				break;
			}
		}
		return orderedRestaurants;
	}

}

class FoodOrderingContreoller {
	private OrderingService orderingService;

	public FoodOrderingContreoller(OrderingService orderingService) {
		this.orderingService = orderingService;
	}

	public void orderFood(String orderId, String restaurantId, String foodItemId) {
		this.orderingService.orderFood(orderId, restaurantId, foodItemId);
	}

	public void rateOrder(String orderId, int rating) {
		this.orderingService.rateOrder(orderId, rating);
	}

	public List<String> getTopRestaurantsByFood(String foodItemId) {
		return this.orderingService.getTopRestaurantsByFood(foodItemId);
	}

	public List<String> getTopRatedRestaurants() {
		return this.orderingService.getTopRatedRestaurants();
	}
}

public class FoodOrdering {

	public static void main(String[] args) {

		OrderingService service = new OrderingService();
		FoodOrderingContreoller controller = new FoodOrderingContreoller(service);

		controller.orderFood("order-0", "restaurant-0", "food-1");
		controller.rateOrder("order-0", 3);

		controller.orderFood("order-1", "restaurant-2", "food-0");
		controller.rateOrder("order-1", 1);

		controller.orderFood("order-2", "restaurant-1", "food-0");
		controller.rateOrder("order-2", 3);

		controller.orderFood("order-3", "restaurant-2", "food-0");
		controller.rateOrder("order-3", 5);

		controller.orderFood("order-4", "restaurant-0", "food-0");
		controller.rateOrder("order-4", 3);

		controller.orderFood("order-5", "restaurant-1", "food-0");
		controller.rateOrder("order-5", 4);

		controller.orderFood("order-6", "restaurant-0", "food-1");
		controller.rateOrder("order-6", 2);

		controller.orderFood("order-7", "restaurant-0", "food-1");
		controller.rateOrder("order-7", 2);

		controller.orderFood("order-8", "restaurant-1", "food-0");
		controller.rateOrder("order-8", 2);

		controller.orderFood("order-9", "restaurant-1", "food-0");
		controller.rateOrder("order-9", 4);

		System.out.println("Top Restaurants for food-0:");
		System.out.println(controller.getTopRestaurantsByFood("food-0"));
		// Expected: [restaurant-1, restaurant-0, restaurant-2]

		System.out.println();

		System.out.println("Top Restaurants for food-1:");
		System.out.println(controller.getTopRestaurantsByFood("food-1"));
		// Expected: [restaurant-0, restaurant-2]

		System.out.println();

		System.out.println("Top Rated Restaurants:");
		System.out.println(controller.getTopRatedRestaurants());
	}

}
