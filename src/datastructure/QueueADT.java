package datastructure;

import java.util.List;

/**
 * Queue Abstract Data Type.
 * A queue follows FIFO: First In, First Out.
 */
public interface QueueADT<T> {
    void enqueue(T item);

    T dequeue();

    T peek();

    boolean isEmpty();

    int size();

    List<T> toList();

    void clear();

    /** Optional console display useful for viva demonstrations. */
    default void display() {
        System.out.println(toList());
    }
}
