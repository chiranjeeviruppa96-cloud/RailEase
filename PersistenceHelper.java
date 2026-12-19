import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.sql.SQLException;

/**
 * Internal persistence helper for restoring generated IDs without changing
 * the finalized domain classes. Keep all reflection isolated in this class.
 */
final class PersistenceHelper {
    private PersistenceHelper() {}

    static void restoreGeneratedID(Object object, String idFieldName,
                                   int id, Class<?> ownerClass,
                                   String nextIDFieldName) throws SQLException {
        try {
            Field idField = object.getClass().getDeclaredField(idFieldName);
            idField.setAccessible(true);
            idField.setInt(object, id);

            Field nextField = ownerClass.getDeclaredField(nextIDFieldName);
            nextField.setAccessible(true);
            int next = nextField.getInt(null);
            if (next <= id) nextField.setInt(null, id + 1);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new SQLException("Could not restore persisted ID for "
                    + object.getClass().getSimpleName() + ".", e);
        }
    }

    /**
     * Reads a private static ID counter (e.g. Route.nextRouteID).
     * Call this BEFORE constructing a model object that is about to be
     * overwritten with a stored ID, then pass the value to adoptPersistedID().
     */
    static int readCounter(Class<?> ownerClass, String counterName) throws SQLException {
        try {
            Field field = ownerClass.getDeclaredField(counterName);
            field.setAccessible(true);
            if (!Modifier.isStatic(field.getModifiers())) {
                throw new SQLException(counterName + " is not a static field.");
            }
            return field.getInt(null);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new SQLException("Could not read ID counter '" + counterName + "'.", e);
        }
    }

    /**
     * Gives a freshly constructed object the ID it has in the database and sets the
     * class counter to max(counterBefore, id + 1).
     *
     * Model constructors always consume the next auto ID. When an object is merely
     * being RELOADED from SQLite that consumed ID is wasted, and without this
     * correction every reload would push the counters higher (seat IDs, route IDs ...).
     */
    static void adoptPersistedID(Object object, String idFieldName, int id,
                                 Class<?> ownerClass, String counterName,
                                 int counterBefore) throws SQLException {
        try {
            Field idField = object.getClass().getDeclaredField(idFieldName);
            idField.setAccessible(true);
            idField.setInt(object, id);

            Field counter = ownerClass.getDeclaredField(counterName);
            counter.setAccessible(true);
            counter.setInt(null, Math.max(counterBefore, id + 1));
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new SQLException("Could not restore persisted ID for "
                    + object.getClass().getSimpleName() + ".", e);
        }
    }

    /** Sets a static counter to max(counterBefore, minimumNext). Used for seat IDs. */
    static void settleCounter(Class<?> ownerClass, String counterName,
                              int counterBefore, int minimumNext) throws SQLException {
        try {
            Field field = ownerClass.getDeclaredField(counterName);
            field.setAccessible(true);
            field.setInt(null, Math.max(counterBefore, minimumNext));
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new SQLException("Could not update ID counter '" + counterName + "'.", e);
        }
    }

    static void setField(Object object, String fieldName, Object value)
            throws SQLException {
        try {
            Field field = object.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(object, value);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new SQLException("Could not restore field '" + fieldName
                    + "' for " + object.getClass().getSimpleName() + ".", e);
        }
    }

    static void advanceStaticCounter(Class<?> ownerClass, String counterName,
                                     int nextValue) throws SQLException {
        try {
            Field field = ownerClass.getDeclaredField(counterName);
            field.setAccessible(true);
            if (!Modifier.isStatic(field.getModifiers())) {
                throw new SQLException(counterName + " is not a static field.");
            }
            if (field.getInt(null) < nextValue) field.setInt(null, nextValue);
        } catch (ReflectiveOperationException | IllegalArgumentException e) {
            throw new SQLException("Could not advance ID counter '"
                    + counterName + "'.", e);
        }
    }
}
