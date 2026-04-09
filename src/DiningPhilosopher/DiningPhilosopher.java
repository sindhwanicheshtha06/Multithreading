package DiningPhilosopher;

import java.util.*;

class DiningPhilosophers {

    private boolean[] forksAvailable;
    private Object forkLock;

    public DiningPhilosophers() {
        this.forksAvailable = new boolean[5];
        this.forkLock = new Object();
        Arrays.fill(forksAvailable, true);
    }

    // call the run() method of any runnable to execute its code
    public void wantsToEat(int philosopher,
            Runnable pickLeftFork,
            Runnable pickRightFork,
            Runnable eat,
            Runnable putLeftFork,
            Runnable putRightFork) throws InterruptedException {
        int leftForkNo = philosopher;
        int rightForkNo = (philosopher + 1) % 5;
        synchronized (this.forkLock) {
            while (this.forksAvailable[leftForkNo] != true || this.forksAvailable[rightForkNo] != true) {
                this.forkLock.wait();
            }
            this.forksAvailable[leftForkNo] = false;
            this.forksAvailable[rightForkNo] = false;  
        }
        pickLeftFork.run();
        pickRightFork.run();
        eat.run();
        synchronized (this.forkLock) {
            putLeftFork.run();
            putRightFork.run();
            this.forksAvailable[leftForkNo] = true;
            this.forksAvailable[rightForkNo] = true;
            this.forkLock.notifyAll();
        }
    }
}