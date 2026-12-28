package togo.web;

import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task1;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task10;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task11;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task12;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task13;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task14;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task15;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task16;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task17;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task18;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task19;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task2;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task20;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task3;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task4;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task5;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task6;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task7;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task8;
import uk.ac.manchester.tornado.api.common.TornadoFunctions.Task9;

/** Stands for a kernel where Java names one, such as Eye::draw. The WGSL has the same name. */
@SuppressWarnings("rawtypes")
public record Kernel(String name) implements Task1<Object>, Task2<Object, Object>, Task3<Object, Object, Object>, Task4<Object, Object, Object, Object>, Task5<Object, Object, Object, Object, Object>, Task6<Object, Object, Object, Object, Object, Object>, Task7<Object, Object, Object, Object, Object, Object, Object>, Task8<Object, Object, Object, Object, Object, Object, Object, Object>, Task9<Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task10<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task11<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task12<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task13<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task14<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task15<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task16<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task17<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task18<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task19<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object>, Task20<Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object, Object> {

    /** The tool puts this in the place of Eye::draw. */
    public static Kernel of(String name) {
        return new Kernel(name);
    }

    private UnsupportedOperationException only() {
        return new UnsupportedOperationException(name + " runs only on the graphics card");
    }

    @Override
    public void apply(Object a1) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14, Object a15) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14, Object a15, Object a16) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14, Object a15, Object a16, Object a17) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14, Object a15, Object a16, Object a17, Object a18) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14, Object a15, Object a16, Object a17, Object a18, Object a19) {
        throw only();
    }

    @Override
    public void apply(Object a1, Object a2, Object a3, Object a4, Object a5, Object a6, Object a7, Object a8, Object a9, Object a10, Object a11, Object a12, Object a13, Object a14, Object a15, Object a16, Object a17, Object a18, Object a19, Object a20) {
        throw only();
    }
}
