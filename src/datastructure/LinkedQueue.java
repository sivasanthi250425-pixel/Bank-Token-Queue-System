package datastructure;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * A real queue implementation using linked nodes.
 * No java.util.Queue and no LinkedList are used.
 *
 * Complexity:
 * enqueue O(1), dequeue O(1), peek O(1), isEmpty O(1), size O(1).
 */
public class LinkedQueue<T> implements QueueADT<T> {
    private Node<T> front;
    private Node<T> rear;
    private int size;

    /** Private inner node class: hidden from the outside world (encapsulation). */
    private static class Node<T> {
        private final T data;
        private Node<T> next;

        private Node(T data) {
            this.data = data;
        }
    }

    @Override
    public void enqueue(T item) {
        Node<T> node = new Node<>(Objects.requireNonNull(item, "Queue item cannot be null."));
        if (isEmpty()) {
            front = node;
        } else {
            rear.next = node;
        }
        rear = node;
        size++;
    }

    @Override
    public T dequeue() {
        if (isEmpty()) {
            return null;
        }
        T value = front.data;
        front = front.next;
        if (front == null) {
            rear = null;
        }
        size--;
        return value;
    }

    @Override
    public T peek() {
        if (isEmpty()) {
            return null;
        }
        return front.data;
    }

    @Override
    public boolean isEmpty() {
        return front == null;
    }

    @Override
    public int size() {
        return size;
    }

    /**
     * Returns a copy for display purposes. The internal linked nodes are never exposed.
     */
    @Override
    public List<T> toList() {
        List<T> items = new ArrayList<>(size);
        Node<T> current = front;
        while (current != null) {
            items.add(current.data);
            current = current.next;
        }
        return items;
    }

    @Override
    public void clear() {
        front = null;
        rear = null;
        size = 0;
    }
}
