package Kafka;

import java.util.*;

class Consumer {
	private Map<String, int[]> offsets;

	public Consumer(String consumerId) {
		this.offsets = new HashMap<>();
	}

	public void addTopicIfRequired(Topic topic) {
		if (this.offsets.containsKey(topic.getName())) {
			return;
		}
		int partitions = topic.getNoOfPartitions();
		this.offsets.put(topic.getName(), new int[partitions]);
	}

	public int getOffset(Topic topic, int partitionId) {
		if (!this.offsets.containsKey(topic.getName())) {
			throw new IllegalArgumentException();
		}
		return this.offsets.get(topic.getName())[partitionId];
	}

	public void updateOffset(Topic topic, int partitionId, int offset) {
		if (!this.offsets.containsKey(topic.getName())) {
			throw new IllegalArgumentException();
		}
		this.offsets.get(topic.getName())[partitionId] = offset;
	}
}

class Topic {
	private String name;
	private int noOfPartition;
	private List<List<String>> messages;
	private Object[] partitionLocks;

	public Topic(String name, int partition) {
		this.name = name;
		this.noOfPartition = partition;
		this.messages = new ArrayList<>();
		this.partitionLocks = new Object[partition];
		this.initializePartitions();
	}

	private void initializePartitions() {
		for (int i = 0; i < this.noOfPartition; i++) {
			this.messages.add(new ArrayList<>());
			this.partitionLocks[i] = new Object();
		}
	}

	public int addMessage(int partitionId, String message) {
		synchronized (this.partitionLocks[partitionId]) {
			this.messages.get(partitionId).add(message);
			return this.messages.get(partitionId).size() - 1;
		}
	}

	public int getNoOfPartitions() {
		return this.noOfPartition;
	}

	public List<String> readMessages(int partitionId, int offset, int maxMessage) {
		List<String> resultMessages = new ArrayList<>();
		synchronized (this.partitionLocks[partitionId]) {
			while (offset < this.messages.get(partitionId).size() && resultMessages.size() < maxMessage) {
				resultMessages.add(this.messages.get(partitionId).get(offset));
				offset++;
			}
		}
		return resultMessages;
	}

	public String getName() {
		return this.name;
	}
}

class StreamingService {
	private Map<String, Topic> topics;
	private Map<String, Consumer> consumers;

	public StreamingService() {
		this.topics = new HashMap<>();
		this.consumers = new HashMap<>();
	}

	public boolean createTopic(String topicName, int partitionCount) {
		if (this.topics.containsKey(topicName)) {
			return false;
		}
		Topic topic = new Topic(topicName, partitionCount);
		this.topics.put(topicName, topic);
		return true;
	}

	public String publish(String topicName, int partitionId, String message) {
		if (!this.topics.containsKey(topicName)) {
			throw new IllegalArgumentException();
		}
		Topic topic = this.topics.get(topicName);
		int offset = topic.addMessage(partitionId, message);
		return "p" + partitionId + ":" + offset;
	}

	public List<String> consume(String topicName, String consumerId, int partitionId, int maxMessages) {
		if (!this.topics.containsKey(topicName)) {
			throw new IllegalArgumentException();
		}
		Consumer consumer = this.consumers.computeIfAbsent(consumerId, k -> new Consumer(consumerId));
		Topic topic = this.topics.get(topicName);
		consumer.addTopicIfRequired(topic);
		int offset = consumer.getOffset(topic, partitionId);
		List<String> resultMessages = topic.readMessages(partitionId, offset, maxMessages);
		consumer.updateOffset(topic, partitionId, offset + resultMessages.size());
		return resultMessages;
	}
}

public class Kafka {

}
