package togo.java.lang.foreign;

import java.nio.ByteOrder;

/** How a number lies in memory. */
public interface ValueLayout {

    long byteSize();

    ByteOrder order();

    ValueLayout withOrder(ByteOrder order);

    OfByte JAVA_BYTE = new Layouts.OfByte(ByteOrder.LITTLE_ENDIAN);
    OfShort JAVA_SHORT = new Layouts.OfShort(ByteOrder.LITTLE_ENDIAN);
    OfShort JAVA_SHORT_UNALIGNED = JAVA_SHORT;
    OfChar JAVA_CHAR = new Layouts.OfChar(ByteOrder.LITTLE_ENDIAN);
    OfChar JAVA_CHAR_UNALIGNED = JAVA_CHAR;
    OfInt JAVA_INT = new Layouts.OfInt(ByteOrder.LITTLE_ENDIAN);
    OfInt JAVA_INT_UNALIGNED = JAVA_INT;
    OfLong JAVA_LONG = new Layouts.OfLong(ByteOrder.LITTLE_ENDIAN);
    OfLong JAVA_LONG_UNALIGNED = JAVA_LONG;
    OfFloat JAVA_FLOAT = new Layouts.OfFloat(ByteOrder.LITTLE_ENDIAN);
    OfFloat JAVA_FLOAT_UNALIGNED = JAVA_FLOAT;
    OfDouble JAVA_DOUBLE = new Layouts.OfDouble(ByteOrder.LITTLE_ENDIAN);
    OfDouble JAVA_DOUBLE_UNALIGNED = JAVA_DOUBLE;

    interface OfByte extends ValueLayout {
        @Override
        OfByte withOrder(ByteOrder order);
    }

    interface OfShort extends ValueLayout {
        @Override
        OfShort withOrder(ByteOrder order);
    }

    interface OfChar extends ValueLayout {
        @Override
        OfChar withOrder(ByteOrder order);
    }

    interface OfInt extends ValueLayout {
        @Override
        OfInt withOrder(ByteOrder order);
    }

    interface OfLong extends ValueLayout {
        @Override
        OfLong withOrder(ByteOrder order);
    }

    interface OfFloat extends ValueLayout {
        @Override
        OfFloat withOrder(ByteOrder order);
    }

    interface OfDouble extends ValueLayout {
        @Override
        OfDouble withOrder(ByteOrder order);
    }
}
