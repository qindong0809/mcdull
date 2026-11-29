package io.gitee.dqcer.mcdull.system.facade.util;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class Base32CodecTest {

    @Test
    void roundTripForKeyBytes() {
        byte[] key = "1024abcd1024abcd1024abcd1024abcd".getBytes(StandardCharsets.UTF_8);

        String encoded = Base32Codec.encode(key);

        assertEquals(52, encoded.length());
        assertArrayEquals(key, Base32Codec.decode(encoded));
    }

    @Test
    void roundTripForEdgeLengths() {
        for (int length = 1; length <= 9; length++) {
            byte[] data = new byte[length];
            for (int i = 0; i < length; i++) {
                data[i] = (byte) (i * 31 + 7);
            }
            assertArrayEquals(data, Base32Codec.decode(Base32Codec.encode(data)));
        }
    }

    @Test
    void emptyInputIsSafe() {
        assertEquals("", Base32Codec.encode(new byte[0]));
        assertArrayEquals(new byte[0], Base32Codec.decode(null));
        assertArrayEquals(new byte[0], Base32Codec.decode(""));
    }

    @Test
    void invalidCharacterIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> Base32Codec.decode("ABC1"));
    }
}
