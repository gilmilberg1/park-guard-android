package app.parkguard

import org.junit.Assert.assertEquals
import org.junit.Test

class CarNameTest {
    @Test fun dropsLongDigitRuns() = assertEquals("Car Multimedia", CarName.tidy("Car Multimedia0000000000"))
    @Test fun keepsShortNumbers() = assertEquals("Mazda 3", CarName.tidy("Mazda 3"))
    @Test fun keepsOnlyDigitsWhenNothingElse() = assertEquals("1234567", CarName.tidy("1234567"))
    @Test fun underscoresToSpaces() = assertEquals("My Car", CarName.tidy("My_Car"))
}
