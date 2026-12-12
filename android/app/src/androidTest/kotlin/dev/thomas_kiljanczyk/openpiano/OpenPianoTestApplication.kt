package dev.thomas_kiljanczyk.openpiano

import dev.zacsweers.metro.createGraphFactory

class OpenPianoTestApplication : OpenPianoApplication() {

    private var testGraph: TestAppGraph? = null

    override val graph: TestAppGraph
        get() = testGraph ?: createGraphFactory<TestAppGraph.Factory>().create(this).also { testGraph = it }

    /** Drops the singletons of the previous test. The next [graph] read creates a new graph. */
    fun resetGraph() {
        testGraph = null
    }
}
