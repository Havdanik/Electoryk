package com.elektoryk.scan.semantic;

import org.junit.Test;
import static org.junit.Assert.*;

public class SemanticFrameTest {
    @Test public void cameraAndMaskDimensionsAreNormalized(){
        assertEquals(0,SemanticFrame.pixelToMask(0,640,160));
        assertEquals(80,SemanticFrame.pixelToMask(320,640,160));
        assertEquals(159,SemanticFrame.pixelToMask(639.99f,640,160));
        assertEquals(80,SemanticFrame.pixelToMask(160,320,160));
    }
    @Test public void invalidPixelsAreNotClampedIntoValidClasses(){
        assertEquals(-1,SemanticFrame.pixelToMask(Float.NaN,640,160));
        assertEquals(-1,SemanticFrame.pixelToMask(Float.POSITIVE_INFINITY,640,160));
        assertEquals(-1,SemanticFrame.pixelToMask(-1,640,160));
        assertEquals(-1,SemanticFrame.pixelToMask(640,640,160));
        assertEquals(-1,SemanticFrame.pixelToMask(0,0,160));
    }
    @Test public void rejectsInconsistentMask(){
        SemanticFrame f=new SemanticFrame(1,2,2,new byte[3],SemanticLabel.UNKNOWN,0,640,480,SemanticModelManager.Flavor.ML_PERF_32);
        assertFalse(f.validGeometry());
        assertEquals(SemanticLabel.UNKNOWN,f.labelAtMask(0,0));
        assertEquals(-1,f.rawLabelAtSource(0,0));
    }
}
