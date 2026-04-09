package FizzBuzz;

enum PrintState {
    Fizzbuzz,
    Fizz,
    Buzz,
    Number
}

class FizzBuzz {
    private int n;
    private PrintState printState;
    private int counter;
    private Object printLock;

    public FizzBuzz(int n) {
        this.n = n;
        this.printState = PrintState.Number;
        this.counter = 1;
        this.printLock = new Object();
    }

    public void fizz(Runnable printFizz) throws InterruptedException {
        while (true) {
            synchronized (this.printLock) {
                while (this.counter <= n && this.printState != PrintState.Fizz) {
                    this.printLock.wait();
                }
                if (this.counter > n) {
                    return;
                }
                printFizz.run();
                this.counter++;
                this.updatePrintState();
                this.printLock.notifyAll();
            }
        }
    }

    public void buzz(Runnable printBuzz) throws InterruptedException {
        while (true) {
            synchronized (this.printLock) {
                while (this.counter <= n && this.printState != PrintState.Buzz) {
                    this.printLock.wait();
                }
                if (this.counter > n) {
                    return;
                }
                printBuzz.run();
                this.counter++;
                this.updatePrintState();
                this.printLock.notifyAll();
            }
        }

    }

    public void fizzbuzz(Runnable printFizzBuzz) throws InterruptedException {
        while (true) {
            synchronized (this.printLock) {
                while (this.counter <= n && this.printState != PrintState.Fizzbuzz) {
                    this.printLock.wait();
                }
                if (this.counter > n) {
                    return;
                }
                printFizzBuzz.run();
                this.counter++;
                this.updatePrintState();
                this.printLock.notifyAll();
            }
        }
    }

    public void number() throws InterruptedException {
        while (true) {
            synchronized (this.printLock) {
                while (this.counter <= n && this.printState != PrintState.Number) {
                    this.printLock.wait();
                }
                if (this.counter > n) {
                    return;
                }
                System.out.println(this.counter);
                this.counter++;
                this.updatePrintState();
                this.printLock.notifyAll();
            }
        }
    }

    private void updatePrintState() {
        if (this.counter % 3 == 0 && this.counter % 5 == 0) {
            this.printState = PrintState.Fizzbuzz;
        } else if (this.counter % 3 == 0 && this.counter % 5 != 0) {
            this.printState = PrintState.Fizz;
        } else if (this.counter % 5 == 0 && this.counter % 3 != 0) {
            this.printState = PrintState.Buzz;
        } else {
            this.printState = PrintState.Number;
        }
    }
}