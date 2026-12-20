import java.util.Iterator;

public interface StringTable<V>
{
    public V getValue(String key);

    public void add(String key, V value);

    public boolean remove(String key);

    public int size();

    public void resize(int capacity);

    public Iterator<String> getKeyIterator();
}
