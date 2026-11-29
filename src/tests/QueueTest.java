package tests;

import java.util.Arrays;
import java.util.List;

import datastructure.LinkedQueue;
import datastructure.QueueADT;
import model.ServiceType;
import model.Token;
import model.WaitTimeEstimate;
import service.TokenService;
import service.WaitTimeService;

/** Plain-Java unit tests for the custom queue and wait time calculation. */
public class QueueTest {
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        if (!run()) {
            System.exit(1);
        }
    }

    public static boolean run() {
        passed = 0;
        failed = 0;
        System.out.println("--- Queue and Wait Time Tests ---");

        testEmptyQueue();
        testEnqueuePeekSize();
        testFifoDequeue();
        testQueueWithTokens();
        testClear();
        testWaitTimeCalculation();

        System.out.println("Queue tests passed: " + passed + ", failed: " + failed);
        return failed == 0;
    }

    private static void testEmptyQueue() {
        QueueADT<String> queue = new LinkedQueue<>();
        check("new queue is empty", queue.isEmpty());
        check("new queue size is 0", queue.size() == 0);
        check("peek on empty queue returns null", queue.peek() == null);
        check("dequeue on empty queue returns null", queue.dequeue() == null);
    }

    private static void testEnqueuePeekSize() {
        QueueADT<String> queue = new LinkedQueue<>();
        queue.enqueue("A");
        queue.enqueue("B");
        queue.enqueue("C");
        check("size after three enqueues is 3", queue.size() == 3);
        check("peek returns first element", "A".equals(queue.peek()));
        check("queue is not empty", !queue.isEmpty());
        check("toList preserves insertion order",
                Arrays.asList("A", "B", "C").equals(queue.toList()));
    }

    private static void testFifoDequeue() {
        QueueADT<String> queue = new LinkedQueue<>();
        queue.enqueue("A");
        queue.enqueue("B");
        queue.enqueue("C");

        check("first dequeue returns A", "A".equals(queue.dequeue()));
        check("second dequeue returns B", "B".equals(queue.dequeue()));
        check("peek after two dequeues returns C", "C".equals(queue.peek()));
        check("size after two dequeues is 1", queue.size() == 1);
        check("third dequeue returns C", "C".equals(queue.dequeue()));
        check("queue is empty after all dequeues", queue.isEmpty());
    }

    private static void testQueueWithTokens() {
        QueueADT<Token> queue = new LinkedQueue<>();
        Token first = makeToken(1, "T-0001");
        Token second = makeToken(2, "T-0002");
        queue.enqueue(first);
        queue.enqueue(second);

        check("token FIFO: first token is dequeued first", first == queue.dequeue());
        check("token FIFO: second token remains at front", second == queue.peek());
    }

    private static void testClear() {
        QueueADT<String> queue = new LinkedQueue<>();
        queue.enqueue("A");
        queue.enqueue("B");
        queue.clear();
        check("clear empties the queue", queue.isEmpty());
        check("clear resets size to 0", queue.size() == 0);
    }

    private static void testWaitTimeCalculation() {
        Token token = makeToken(7, "T-0007");
        TokenService fakeService = new TokenService() {
            @Override
            public synchronized int getWaitingPosition(int tokenId) {
                return tokenId == 7 ? 3 : 0;
            }
        };
        WaitTimeService service = new WaitTimeService(fakeService);

        WaitTimeEstimate twoCounters = service.estimate(token, 5, 2);
        check("wait time position is read from queue", twoCounters.getQueuePosition() == 3);
        check("customers ahead is position minus one", twoCounters.getCustomersAhead() == 2);
        check("available counters are recorded", twoCounters.getAvailableCounters() == 2);
        check("wait time divides customers ahead by free counters", twoCounters.getEstimatedMinutes() == 5);
        check("wait time summary mentions average service time",
                twoCounters.getSummary().contains("average service time"));

        WaitTimeEstimate noFreeCounter = service.estimate(token, 5, 0);
        check("zero free counters uses one effective counter", noFreeCounter.getEffectiveCounters() == 1);
        check("zero free counters gives conservative estimate", noFreeCounter.getEstimatedMinutes() == 10);
    }

    private static Token makeToken(int id, String number) {
        Token token = new Token(number, 1, ServiceType.OTHER);
        token.setTokenId(id);
        return token;
    }

    private static void check(String name, boolean condition) {
        if (condition) {
            passed++;
            System.out.println("PASS: " + name);
        } else {
            failed++;
            System.out.println("FAIL: " + name);
        }
    }
}
