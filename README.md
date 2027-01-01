# Demo to go

Turns a TornadoVM demo with a web page into a site that runs in the visitor's browser alone. No server, no Java and no installation: the kernels run on the visitor's graphics card through WebGPU, and the rest of the demo's Java runs as JavaScript.

![A fly's brain, converted, in the browser](media/brain.jpg)

Not every demo can go. The tool first says what stands in the way, with file and line, and it never builds a page that quietly does less than the demo. Whatever is left out, the visitor can read on the page.

## Start

You need macOS or Linux, Java 25, and a TornadoVM that was built with `BACKEND=webgpu`. Its compiler writes the WGSL of the kernels.

```bash
export TORNADOVM_HOME=/path/to/a/tornadovm/with/webgpu
```

```bash
./togo check ../what-if
```

```bash
./togo convert ../what-if -o ../what-if-web
```

```bash
./togo serve ../what-if-web
```

The first command builds the tool. The last one shows the site at http://localhost:8400. The site itself is the folder `target/site`: copy it to any web server, also into a folder of one. It has to be served as `https`, or from localhost, because browsers offer WebGPU only there.

The demo is only read, never changed.

## What check says

```
planets-heartbeat: 4 things stand in the way
  Kernels: 6 of 6 work with WebGPU
  The page talks to Java through /earth, /here
  Has to change, or be left out:
    demo.quake.Feed.direct (Feed.java:105): It needs java.net.Socket, java.net.InetSocketAddress
    ...
  Good to know:
    demo.quake.Store.get (Store.java:45): asks another server. The browser allows that only if the other server allows pages to ask it (CORS)
    ...
```

It looks only at Java that the demo can reach. Its exit code is 0 if nothing stands in the way, and 1 otherwise.

`check` knows whether classes and methods exist in the browser. It does not know whether a demo is fast enough there, or whether another server answers. So open the page, and try all of it.

## When something stands in the way

There are three ways, and they can be combined:

- **Leave it out**, with words for the visitor. The page then has a small note, "What is different in this version".

  ```bash
  ./togo convert ../demo -o ../demo-web --leave-out "demo.sky.Voice=The narrator is silent here."
  ```

  When the demo calls something that was left out, Java gets an exception with these words.
- **Change the converted project.** `convert` writes a usual Maven project, also if it cannot build the site yet. Change its Java, then `./togo build <folder>`, or `./mvnw package` inside of the project.
- **Write a recipe**, if the demo is still changing and you want to convert it again later. It is a folder with
  - `togo.txt`: what to leave out, notes for the visitor, in which addresses become links, and large files that are fetched once and put into the site;
  - `changes.patch`: changes to the demo's files. If the demo has changed so much that it does not fit, the tool stops;
  - other files, which are added to the demo or take the place of its own.

  ```
  leave out demo.sky.Voice: The narrator is silent here.
  note: This version shows fewer stars. The original: https://example.org/stars
  file data/stars.bin: https://example.org/stars.bin
  ```

There are four recipes in [recipes](recipes), and this is how to use one:

```bash
./togo convert ../baby1948 --recipe recipes/baby1948 -o ../baby1948-web
```

Java that is written for the browser can load a large file of the site with `togo.web.Resources.fetch`, as [Data.java](recipes/a-brain-in-a-jar/src/main/java/demo/brain/Data.java) does. `Resources.giveBack` frees Java's copy of a large array that only the kernels need after the first execution, as in the [recipe for manchester](recipes/manchester/changes.patch).

A converted project keeps the WGSL in `src/main/wgsl`. As long as no kernel changes, it builds without TornadoVM.

## The demos

These run in the browser. Each one was compared with the original on the JVM, on an Apple GPU, with Chrome:

| Demo | How | Kernels | Site | Compared with the original |
| --- | --- | --- | --- | --- |
| what-if | as it is | 1 of 1 | 1.8 MB | In all 13 goals, the same best player and the same films. Chances differ by at most 0.03 percentage points |
| baby1948 | with a recipe | 12 of 12 | 7.7 MB | The whole memory of 1,048,576 machines after 6,000 instructions is identical. No value in four pictures differs by more than 1 of 255. The first story has the same words |
| a-brain-in-a-jar | with a recipe | 7 of 7 | 167 MB | The spikes of all 138,639 neurons over 200 steps are identical, and so is the picture |
| manchester | with a recipe | 7 of 7 | 246 MB | All maps, heights, houses and walls that go to the graphics card are identical. In ten pictures of the film, no value differs by more than 15 of 255, and the mean difference is below 0.25 |
| our-juniverse | with a recipe | 22 of 22 | 187 MB | The 3D models are identical, and the music differs by at most 1 of 32,767. The same texts, eclipse and number of safe landings, and two of 13 pictures of the sky are identical in the middle. The orbits of the asteroids are rounded: today that moves a typical one by about 500 km |

What visitors of these versions miss: in baby1948 the narrator has his own voice only in the tutorial, the explanation of the story and the first story, which were recorded, and speaks about running programs and other stories with a voice of the visitor's computer, the page does not say how busy the computer is, and "Find a program" compares the GPU with plain Java on one core, not with the Vector API on all cores. The brain needs about 1 GB of memory, which is too much for most phones. Manchester needs several GB, and about 27 seconds to start instead of 9. In our-juniverse nobody answers questions, hands do not steer, and the narrator speaks about the sky above a town with a voice of the visitor's computer; everything else was recorded. It needs up to 3 GB of memory while it starts, which takes about 15 seconds.

These do not convert as they are. All were checked, none was changed:

| Demo | Kernels | Things in the way | What they are |
| --- | --- | --- | --- |
| planets-heartbeat | 6 of 6 | 4 | Live data over raw sockets, and a neural network (jitNN) that listens |
| edit-the-universe | 7 of 7 | 4 | Compiles the visitor's law of gravity with `javac` while it runs, and asks a language model (jitLLM) |
| beat-the-machine | 1 of 1 | 9 | The forecasts of jitCast, which are the point of the demo, and a room for several phones, which needs a server |
| big-jar-bang | 9 of 9 | 19 | Starts and watches other JVMs, which is its point. Also a voice and neural networks |
| voxelflow | | | A Minecraft mod: there is no web page and no Maven build |

For planets-heartbeat, edit-the-universe and our-juniverse, a version with less in it is possible: leave the extras out, or change them. beat-the-machine and big-jar-bang would lose what they are about.

## How it works

1. The demo is copied, without Quarkus' build, and Maven compiles it.
2. The tool finds all kernels in the task graphs. TornadoVM's compiler turns each one into WGSL.
3. It reads the annotations that Quarkus would read: endpoints, WebSockets, injected objects, settings, start and end. From these it writes the Java that puts the demo together.
4. [TeaVM](https://teavm.org) turns the demo's Java into JavaScript. Calls to TornadoVM, Quarkus, Jackson and some classes of the JDK go to the classes in [runtime](runtime), which have the same methods. So the demo's `TaskGraph`, `KernelContext`, `GridScheduler` and `TornadoExecutionPlan` code stays as it is.
5. In the browser, all this runs in a worker beside the page. The page's own scripts stay as they are too: `fetch` and `WebSocket` to the demo's addresses reach the worker, and never leave the computer.

Memory of the graphics card is kept between two runs, as in TornadoVM, and only copied when the graph says so.

## Limits

- **Browser.** It needs WebGPU: current Chrome, Edge and Safari have it, Firefox not everywhere. Without it, the page says so. It was tested only with Chrome on a Mac.
- **One core.** All Java threads share one core, and take turns only when one of them waits. A long calculation in plain Java stops the demo's other threads until it waits, sleeps or calls `Thread.yield()`.
- **Kernels** cannot use `double` or 64-bit `long`, because WGSL has neither. Some browsers allow only 8 arrays per kernel. There, the smallest arrays share their memory.
- **Not there at all:** the Vector API, sockets, processes, class loading and `javac`, reflection on methods, management beans, mapped files, and libraries that need one of these. `check` names each use.
- **Numbers.** Integers and `float`, `double` calculations are the same as on the JVM. These can differ: the last digit of `DoubleStream.sum`, and the numbers that `nextGaussian` and `nextExponential` draw from generators other than `Random`. They are as likely, but not the same.
- **Texts** are formatted the English way. For other languages, `String.format` throws an exception.
- **Files** that the demo writes are in memory, and gone when the page closes.
- **Other servers** answer only if they allow pages to ask them (CORS).
- **Elements** of the page, such as `<img src="/api/photo/1">`, do not reach the demo's Java. `check` finds them. Use `fetch` instead.
- **Several visitors** do not see each other. Each one has a demo of their own.
- **Large sites.** Some hosts refuse large files. GitHub Pages, for one, takes none over 100 MB.

## Tests

```bash
./mvnw package
```

The tests convert small demos and open them in a real Chrome without a window. One of them does several hundred small things with Java's own classes, and compares the browser's answers with the JVM's, letter by letter. Tests that need Chrome or a TornadoVM with WebGPU are skipped where there is none. The variable `CHROME` can name the browser's program.
