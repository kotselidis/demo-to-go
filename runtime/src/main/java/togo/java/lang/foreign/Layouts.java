package togo.java.lang.foreign;

import java.nio.ByteOrder;

final class Layouts {

    private Layouts() {
    }

    record OfByte(ByteOrder order) implements ValueLayout.OfByte {
        @Override
        public long byteSize() {
            return 1;
        }

        @Override
        public ValueLayout.OfByte withOrder(ByteOrder order) {
            return new Layouts.OfByte(order);
        }
    }

    record OfShort(ByteOrder order) implements ValueLayout.OfShort {
        @Override
        public long byteSize() {
            return 2;
        }

        @Override
        public ValueLayout.OfShort withOrder(ByteOrder order) {
            return new Layouts.OfShort(order);
        }
    }

    record OfChar(ByteOrder order) implements ValueLayout.OfChar {
        @Override
        public long byteSize() {
            return 2;
        }

        @Override
        public ValueLayout.OfChar withOrder(ByteOrder order) {
            return new Layouts.OfChar(order);
        }
    }

    record OfInt(ByteOrder order) implements ValueLayout.OfInt {
        @Override
        public long byteSize() {
            return 4;
        }

        @Override
        public ValueLayout.OfInt withOrder(ByteOrder order) {
            return new Layouts.OfInt(order);
        }
    }

    record OfLong(ByteOrder order) implements ValueLayout.OfLong {
        @Override
        public long byteSize() {
            return 8;
        }

        @Override
        public ValueLayout.OfLong withOrder(ByteOrder order) {
            return new Layouts.OfLong(order);
        }
    }

    record OfFloat(ByteOrder order) implements ValueLayout.OfFloat {
        @Override
        public long byteSize() {
            return 4;
        }

        @Override
        public ValueLayout.OfFloat withOrder(ByteOrder order) {
            return new Layouts.OfFloat(order);
        }
    }

    record OfDouble(ByteOrder order) implements ValueLayout.OfDouble {
        @Override
        public long byteSize() {
            return 8;
        }

        @Override
        public ValueLayout.OfDouble withOrder(ByteOrder order) {
            return new Layouts.OfDouble(order);
        }
    }
}
