package PubSub;

import java.util.*;

enum SubscriberState {
	Active, Inactive
}

class Message {
	private String eventType;
	private String payload;

	public Message(String eventType, String payload) {
		this.eventType = eventType;
		this.payload = payload;
	}

	public String getEventType() {
		return this.eventType;
	}
}

class Subscriber {
	private String subscriberId;
	private Set<String> eventTypes;
	private int cursor;
	private int messagesProcessed;
	private SubscriberState state;

	public Subscriber(String subscriberId, int cursor) {
		this.subscriberId = subscriberId;
		this.eventTypes = new HashSet<>();
		this.cursor = cursor;
		this.messagesProcessed = 0;
		this.state = SubscriberState.Active;
	}

	public void registerEventTypes(List<String> newEvents) {
		this.eventTypes.clear();
		eventTypes.addAll(newEvents);
	}

	public void deActivateSubscriber() {
		this.state = SubscriberState.Inactive;
	}

	public void reactivateSubscriber(int newCursor) {
		this.cursor = newCursor;
		this.state = SubscriberState.Active;
	}

	public boolean hasEventType(String eventType) {
		return this.eventTypes.contains(eventType);
	}

	public void update(List<Message> messageQueue) {
		if (this.state != SubscriberState.Active) {
			return;
		}
		while (cursor < messageQueue.size()) {
			Message nextMessage = messageQueue.get(cursor);
			if (this.eventTypes.contains(nextMessage.getEventType())) {
				this.messagesProcessed++;
			}
			this.cursor++;
		}

	}

	public int getProcessesMessages() {
		return this.messagesProcessed;
	}
}

class QueueManager {

	private Map<String, Subscriber> subscribers;
	private List<Message> messageQueue;

	public QueueManager() {
		this.subscribers = new HashMap<>();
		this.messageQueue = new ArrayList<>();
	}

	public void addSubscriber(String subscriberId, List<String> eventTypesToProcess) {
		Subscriber subscriber;
		if (this.subscribers.containsKey(subscriberId)) {
			subscriber = this.subscribers.get(subscriberId);
			subscriber.reactivateSubscriber(this.messageQueue.size());
		} else {
			subscriber = new Subscriber(subscriberId, this.messageQueue.size());
			this.subscribers.put(subscriberId, subscriber);
		}
		subscriber.registerEventTypes(eventTypesToProcess);
	}

	public void removeSubscriber(String subscriberId) {
		if (!this.subscribers.containsKey(subscriberId)) {
			return;
		}
		this.subscribers.get(subscriberId).deActivateSubscriber();
	}

	public void sendMessage(String eventType, String message) {
		this.messageQueue.add(new Message(eventType, message));
		for (Subscriber subscriber : this.subscribers.values()) {
			subscriber.update(this.messageQueue);
		}
	}

	public int countProcessedMessages(String subscriberId) {
		if (this.subscribers.containsKey(subscriberId)) {
			return this.subscribers.get(subscriberId).getProcessesMessages();
		}
		return 0;
	}
}

public class PubSub {

}
