package net.easecation.ghosty.util;

import cn.nukkit.entity.data.Skin;
import cn.nukkit.utils.BinaryStream;
import cn.nukkit.utils.SerializedImage;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PersistenceBinaryStreamHelperSkinTest {

    @Test
    void getSkinFallsBackOnNonLegacySkinAndCapeWhilePreservingStreamOffset() {
        BinaryStream stream = new BinaryStream();
        stream.putString("hd-skin-id");
        stream.putByteArray(new byte[256 * 256 * 4]);
        stream.putByteArray(new byte[16]);
        stream.putString("geometry.humanoid.custom");
        stream.putString("{\"geometry\":true}");
        stream.putUnsignedVarInt(42);

        Skin decoded = PersistenceBinaryStreamHelper.getSkin(stream);

        assertEquals("hd-skin-id", decoded.getSkinId());
        assertArrayEquals(Skin.FULL_WHITE_SKIN, decoded.getSkinData().data);
        assertEquals(0, decoded.getCapeData().data.length);
        assertEquals("geometry.humanoid.custom", decoded.getGeometryName());
        assertEquals("{\"geometry\":true}", decoded.getGeometryData());
        assertEquals(42L, stream.getUnsignedVarInt());
    }

    @Test
    void putSkinNormalizesNonLegacyValidSkin() {
        Skin hdSkin = new Skin();
        hdSkin.setSkinId("valid-hd-skin");
        hdSkin.setSkinData(new SerializedImage(256, 256, new byte[256 * 256 * 4]));
        hdSkin.setCapeData(SerializedImage.EMPTY);
        hdSkin.setGeometryName("geometry.humanoid.custom");
        hdSkin.setGeometryData("{}");

        assertTrue(hdSkin.isValid());
        assertFalse(hdSkin.isValidLegacy());

        BinaryStream stream = new BinaryStream();
        PersistenceBinaryStreamHelper.putSkin(stream, hdSkin);

        Skin roundTripped = PersistenceBinaryStreamHelper.getSkin(stream);
        assertEquals("valid-hd-skin", roundTripped.getSkinId());
        assertArrayEquals(Skin.FULL_WHITE_SKIN, roundTripped.getSkinData().data);
        assertEquals(0, roundTripped.getCapeData().data.length);
        assertEquals("geometry.humanoid.custom", roundTripped.getGeometryName());
        assertEquals("{}", roundTripped.getGeometryData());
    }

    @Test
    void legacySkinAndStandardCapeRoundTripUnchanged() {
        byte[] legacySkinBytes = new byte[Skin.DOUBLE_SKIN_SIZE];
        Arrays.fill(legacySkinBytes, (byte) 0x5A);
        byte[] standardCapeBytes = new byte[Skin.SINGLE_SKIN_SIZE];
        Arrays.fill(standardCapeBytes, (byte) 0x3C);

        Skin legacySkin = new Skin();
        legacySkin.setSkinId("legacy-64x64");
        legacySkin.setSkinData(legacySkinBytes);
        legacySkin.setCapeData(standardCapeBytes);
        legacySkin.setGeometryName("geometry.humanoid.customSlim");
        legacySkin.setGeometryData("{\"format_version\":\"1.12.0\"}");

        BinaryStream stream = new BinaryStream();
        PersistenceBinaryStreamHelper.putSkin(stream, legacySkin);

        Skin roundTripped = PersistenceBinaryStreamHelper.getSkin(stream);
        assertEquals("legacy-64x64", roundTripped.getSkinId());
        assertArrayEquals(legacySkinBytes, roundTripped.getSkinData().data);
        assertArrayEquals(standardCapeBytes, roundTripped.getCapeData().data);
        assertEquals("geometry.humanoid.customSlim", roundTripped.getGeometryName());
        assertEquals("{\"format_version\":\"1.12.0\"}", roundTripped.getGeometryData());
    }
}
