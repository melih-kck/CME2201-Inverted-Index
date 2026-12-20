import java.util.Iterator;
import java.util.NoSuchElementException;

public class HashTable<V> implements StringTable<V>
{
    private enum State
    {
        CURRENT, REMOVED
    }

    private static class Entry<V>
    {
        final String key;
        V value;
        State state;

        Entry(String key, V value)
        {
            this.key = key;
            this.value = value;
            state = State.CURRENT;
        }
    }

    private final HashPolicy policy;
    private Entry<V>[] entries;
    private int size;
    private int probePrime;

    public HashTable(HashPolicy policy, int capacity)
    {
        this.policy = policy;
        allocate(capacity);
    }

    private static boolean isPrime(int number)
    {
        if (number < 2)
        {
            return false;
        }
        for (int divisor = 2; divisor <= number / divisor; divisor++)
        {
            if (number % divisor == 0)
            {
                return false;
            }
        }
        return true;
    }

    @SuppressWarnings("unchecked")
    private void allocate(int requestedCapacity)
    {
        int capacity = Math.max(3, requestedCapacity);
        while (!isPrime(capacity))
        {
            capacity++;
        }
        entries = (Entry<V>[]) new Entry<?>[capacity];
        probePrime = capacity - 1;
        while (!isPrime(probePrime))
        {
            probePrime--;
        }
    }

    // Keep the first removed slot, but continue looking for the key.
    private int probe(String key)
    {
        int capacity = entries.length;
        int slot = policy.hashMod(key, capacity);
        int step = 1;
        int firstRemoved = -1;
        int collisions = 0;

        for (int visited = 0; visited < capacity; visited++)
        {
            Entry<V> entry = entries[slot];
            if (entry == null)
            {
                break;
            }
            if (entry.state == State.CURRENT)
            {
                if (entry.key.equals(key))
                {
                    policy.collisions += collisions;
                    return slot;
                }
                collisions++;
            }
            else if (firstRemoved == -1)
            {
                firstRemoved = slot;
            }
            if (visited == 0 && policy.probing == HashPolicy.Probing.DH)
            {
                step = probePrime - policy.hashMod(key, probePrime);
            }
            if (slot >= capacity - step)
            {
                slot -= capacity - step;
            }
            else
            {
                slot += step;
            }
        }

        policy.collisions += collisions;
        return firstRemoved >= 0 ? firstRemoved : slot;
    }

    private int locate(String key)
    {
        int slot = probe(key);
        Entry<V> entry = entries[slot];
        if (entry != null && entry.state == State.CURRENT && entry.key.equals(key))
        {
            return slot;
        }
        return -1;
    }

    @Override
    public V getValue(String key)
    {
        int slot = locate(key);
        return slot == -1 ? null : entries[slot].value;
    }

    @Override
    public void add(String key, V value)
    {
        if (value == null)
        {
            throw new IllegalArgumentException("A value is required.");
        }

        int slot = probe(key);
        Entry<V> entry = entries[slot];
        if (entry != null && entry.state == State.CURRENT)
        {
            entry.value = value;
            return;
        }

        if ((size + 1L) * 100 >= (long) entries.length * policy.loadPercent)
        {
            if (entries.length > Integer.MAX_VALUE / 2)
            {
                throw new IllegalStateException("Cannot double the table capacity.");
            }
            resize(entries.length * 2);
            slot = probe(key);
        }
        entries[slot] = new Entry<>(key, value);
        size++;
    }

    @Override
    public boolean remove(String key)
    {
        int slot = locate(key);
        if (slot == -1)
        {
            return false;
        }

        entries[slot].state = State.REMOVED;
        entries[slot].value = null;
        size--;
        return true;
    }

    @Override
    public int size()
    {
        return size;
    }

    @Override
    public void resize(int capacity)
    {
        if (capacity < 3 || (long) size * 100 >= (long) capacity * policy.loadPercent)
        {
            throw new IllegalArgumentException("Capacity too small for the current load.");
        }

        Entry<V>[] oldEntries = entries;
        allocate(capacity);
        for (int i = 0; i < oldEntries.length; i++)
        {
            Entry<V> entry = oldEntries[i];
            if (entry != null && entry.state == State.CURRENT)
            {
                entries[probe(entry.key)] = entry;
            }
        }
    }

    private class KeyIterator implements Iterator<String>
    {
        private int slot;

        @Override
        public boolean hasNext()
        {
            while (slot < entries.length)
            {
                if (entries[slot] != null && entries[slot].state == State.CURRENT)
                {
                    return true;
                }
                slot++;
            }
            return false;
        }

        @Override
        public String next()
        {
            if (!hasNext())
            {
                throw new NoSuchElementException();
            }
            String key = entries[slot].key;
            slot++;
            return key;
        }
    }

    @Override
    public Iterator<String> getKeyIterator()
    {
        return new KeyIterator();
    }
}
