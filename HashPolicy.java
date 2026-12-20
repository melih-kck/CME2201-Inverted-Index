// The word table and the document tables share one policy and collision counter.
public class HashPolicy
{
    public enum Function
    {
        SSF, PAF
    }

    public enum Probing
    {
        LP, DH
    }

    final int loadPercent;
    final Function function;
    final Probing probing;
    long collisions;

    public HashPolicy(int loadPercent, Function function, Probing probing)
    {
        if (loadPercent != 50 && loadPercent != 80)
        {
            throw new IllegalArgumentException("Load threshold must be 50 or 80 percent.");
        }
        this.loadPercent = loadPercent;
        this.function = function;
        this.probing = probing;
    }

    public int hashMod(String key, int modulus)
    {
        long hash = 0;
        for (int i = 0; i < key.length(); i++)
        {
            char character = key.charAt(i);
            int value = character;
            if (character >= 'a' && character <= 'z')
            {
                value = character - 'a' + 1;
            }
            else if (character >= 'A' && character <= 'Z')
            {
                value = character - 'A' + 1;
            }

            if (function == Function.SSF)
            {
                hash += value;
            }
            else
            {
                hash = (33 * hash + value) % modulus;
            }
        }
        return (int) (hash % modulus);
    }
}
