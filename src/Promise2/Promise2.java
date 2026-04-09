package Promise2;

import java.util.*;

class BlockingQueue<T> {
	private Queue<T> linkedQueue;

	public BlockingQueue() {
		this.linkedQueue = new LinkedList<>();
	}

	public synchronized void enqueue(T task) {
		this.linkedQueue.add(task);
		this.notifyAll();
	}

	public synchronized T dequeue() throws InterruptedException {
		while (this.linkedQueue.size() == 0) {
			this.wait();
		}
		return this.linkedQueue.remove();
	}
}

class WorkerRunnable implements Runnable {
	private BlockingQueue<Runnable> taskQueue;

	public WorkerRunnable(BlockingQueue<Runnable> taskQueue) {
		this.taskQueue = taskQueue;
	}

	@Override
	public void run() {
		while (true) {
			try {
				Runnable nextTask = this.taskQueue.dequeue();
				nextTask.run();
			} catch (InterruptedException e) {
				e.printStackTrace();
				return;
			}
		}
	}
}

class Scheduler {
	private BlockingQueue<Runnable> taskQueue;
	private Thread worker;
	private WorkerRunnable workerRunnable;

	public Scheduler() {
		this.taskQueue = new BlockingQueue<Runnable>();
		this.workerRunnable = new WorkerRunnable(this.taskQueue);
		this.worker = new Thread(this.workerRunnable);
		this.worker.start();
	}

	public void schedule(Runnable task) {
		this.taskQueue.enqueue(task);
	}
}

enum PromiseState {
	PENDING, FULFILLED, REJECTED
}

interface IThenCallback<T, R> {
	R apply(T value) throws Exception;
}

interface ICatchCallback<T> {
	T apply(Throwable error) throws Exception;
}

interface ISuccessHandler<T> {
	void onSuccess(T value);
}

interface IFailureHandler {
	void onFailure(Throwable error);
}

interface IResolver<T> {
	void resolve(T value);
}

interface IRejector {
	void reject(Throwable error);
}

interface IExecutor<T> {
	void execute(IResolver<T> resolver, IRejector rejector);
}

class SuccessHandler<T, R> implements ISuccessHandler<T> {

	private IThenCallback<T, R> callback;
	private Promise2<R> nextPromise;

	public SuccessHandler(IThenCallback<T, R> callback, Promise2<R> nextPromise) {
		this.callback = callback;
		this.nextPromise = nextPromise;
	}

	@Override
	public void onSuccess(T value) {
		try {
			R result = this.callback.apply(value);
			this.nextPromise.internalResolve(result);
		} catch (Throwable error) {
			this.nextPromise.internalReject(error);
		}
	}
}

class FailureHandler<T> implements IFailureHandler {

	private ICatchCallback<T> catchCallback;
	private Promise2<T> nextPromise;

	public FailureHandler(ICatchCallback<T> catchCallback, Promise2<T> promise) {
		this.catchCallback = catchCallback;
		this.nextPromise = promise;
	}

	@Override
	public void onFailure(Throwable error) {
		try {
			T result = this.catchCallback.apply(error);
			nextPromise.internalResolve(result);
		} catch (Throwable e) {
			this.nextPromise.internalReject(e);
		}
	}

}

class ResolverHandler<T> implements IResolver<T> {

	private Promise2<T> promise;

	public ResolverHandler(Promise2<T> promise) {
		this.promise = promise;
	}

	@Override
	public void resolve(T value) {
		this.promise.internalResolve(value);
	}
}

class RejectorHandler<T> implements IRejector {

	private Promise2<T> promise;

	public RejectorHandler(Promise2<T> promise) {
		this.promise = promise;
	}

	@Override
	public void reject(Throwable error) {
		this.promise.internalReject(error);
	}
}

class SleepExecutor implements IExecutor<Integer> {

	@Override
	public void execute(IResolver<Integer> resolver, IRejector rejector) {
		try {
			Thread.sleep(10000);
			resolver.resolve(100);
		} catch (InterruptedException e) {
			e.printStackTrace();
			rejector.reject(e);
		}
	}
}

class SuccessRunnable<T> implements Runnable {
	private ISuccessHandler<T> successHandler;
	private T value;

	public SuccessRunnable(ISuccessHandler<T> successHandler, T value) {
		this.successHandler = successHandler;
		this.value = value;
	}

	@Override
	public void run() {
		this.successHandler.onSuccess(value);
	}
}

class FailureRunnable implements Runnable {

	private IFailureHandler handler;
	private Throwable error;

	public FailureRunnable(IFailureHandler handler, Throwable error) {
		this.handler = handler;
		this.error = error;
	}

	@Override
	public void run() {
		this.handler.onFailure(error);
	}

}

public class Promise2<T> {

	private PromiseState state;
	private T value;
	private Throwable error;
	private List<ISuccessHandler<T>> successHandlers;
	private List<IFailureHandler> failureHandlers;
	private final static Scheduler scheduler = new Scheduler();

	public Promise2() {
		this.state = PromiseState.PENDING;
		this.value = null;
		this.error = null;
		this.successHandlers = new ArrayList<>();
		this.failureHandlers = new ArrayList<>();
	}

	public Promise2(IExecutor<T> executor) {
		this();
		IResolver<T> resolver = new ResolverHandler<T>(this);
		IRejector rejector = new RejectorHandler<T>(this);
		try {
			executor.execute(resolver, rejector);
		} catch (Throwable error) {
			this.internalReject(error);
		}
	}

	public synchronized void internalResolve(T value) {
		if (this.state == PromiseState.PENDING) {
			this.state = PromiseState.FULFILLED;
			this.value = value;
			for (ISuccessHandler<T> handler : this.successHandlers) {
				scheduler.schedule(new SuccessRunnable<T>(handler, this.value));
			}
			this.successHandlers.clear();
			this.failureHandlers.clear();
		}
	}

	public synchronized void internalReject(Throwable error) {
		if (this.state == PromiseState.PENDING) {
			this.state = PromiseState.REJECTED;
			this.error = error;
			for (IFailureHandler handler : this.failureHandlers) {
				scheduler.schedule(new FailureRunnable(handler, this.error));
			}
			this.failureHandlers.clear();
			this.successHandlers.clear();
		}
	}

	public synchronized <R> Promise2<R> then(IThenCallback<T, R> thenCallback) {
		Promise2<R> nextPromise = new Promise2<R>();
		ISuccessHandler<T> successHandler = new SuccessHandler<T, R>(thenCallback, nextPromise);
		if (this.state == PromiseState.PENDING) {
			this.successHandlers.add(successHandler);
		} else if (this.state == PromiseState.REJECTED) {
			nextPromise.internalReject(this.error);
		} else if (this.state == PromiseState.FULFILLED) {
			scheduler.schedule(new SuccessRunnable<T>(successHandler, this.value));
		}
		return nextPromise;
	}

	public synchronized Promise2<T> registerCatch(ICatchCallback<T> catchCallback) {
		Promise2<T> nextPromise = new Promise2<T>();
		IFailureHandler failureHandler = new FailureHandler<T>(catchCallback, nextPromise);
		if (this.state == PromiseState.PENDING) {
			this.failureHandlers.add(failureHandler);
		} else if (this.state == PromiseState.REJECTED) {
			scheduler.schedule(new FailureRunnable(failureHandler, this.error));
		} else if (this.state == PromiseState.FULFILLED) {
			nextPromise.internalResolve(this.value);
		}
		return nextPromise;
	}

}

class Main {
	public static void main(String[] args) {
		IExecutor<Integer> executor = new SleepExecutor();
		Promise2<Integer> promise = new Promise2<Integer>(executor);
		System.out.println(promise);
	}
}
