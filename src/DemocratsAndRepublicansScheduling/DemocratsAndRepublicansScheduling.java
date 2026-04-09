package DemocratsAndRepublicansScheduling;

import java.util.*;

enum PersonType {
	Democrat, Republican, None
}

class Person {
	private PersonType type;

	public Person(PersonType type) {
		this.type = type;
	}

	public PersonType getType() {
		return this.type;
	}

	public PersonType getOppositeType() {
		if (this.type == PersonType.Republican) {
			return PersonType.Democrat;
		} else if (type == PersonType.Democrat) {
			return PersonType.Republican;
		} else {
			return null;
		}
	}
}

class BathroomState {
	private PersonType persontype;
	private int count;

	public BathroomState() {
		this.persontype = PersonType.None;
		this.count = 0;
	}

	public PersonType getPersonType() {
		return this.persontype;
	}

	public int getCount() {
		return this.count;
	}

	public void updatePersonType(PersonType type) {
		this.persontype = type;
	}

	public void incCount() {
		this.count++;
	}

	public void decCount() {
		this.count--;
	}
}

public class DemocratsAndRepublicansScheduling {

	private BathroomState state;
	private Queue<Person> waitingDemocrats;
	private Queue<Person> waitingRepublicans;
	private Object stateLock;

	public DemocratsAndRepublicansScheduling() {
		this.state = new BathroomState();
		this.waitingDemocrats = new LinkedList<>();
		this.waitingRepublicans = new LinkedList<>();
		this.stateLock = new Object();
	}

	private Queue<Person> getWaitingQueue(PersonType type) {
		if (type == PersonType.Democrat) {
			return this.waitingDemocrats;
		} else {
			return this.waitingRepublicans;
		}
	}

	public void enter(Person person, Runnable enter) throws InterruptedException {
		synchronized (this.stateLock) {
			if (person.getType() == PersonType.Democrat) {
				this.waitingDemocrats.add(person);
			} else {
				this.waitingRepublicans.add(person);
			}
			while (this.state.getCount() == 3
					|| (this.state.getPersonType() != PersonType.None
							&& this.state.getPersonType() == person.getOppositeType())
					|| this.getWaitingQueue(person.getType()).peek() != person) {
				this.stateLock.wait();
			}
			this.state.updatePersonType(person.getType());
			this.state.incCount();
			Queue<Person> waitingQueue = this.getWaitingQueue(person.getType());
			waitingQueue.remove();
		}
		enter.run();
	}

	public void leave(Person person, Runnable leave) {
		leave.run();
		synchronized (this.stateLock) {
			this.state.decCount();
			if (this.state.getCount() == 0) {
				this.state.updatePersonType(PersonType.None);
			}
			this.stateLock.notifyAll();
		}
	}
}
