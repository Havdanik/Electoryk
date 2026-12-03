package com.elektoryk.scan.semantic;

/** Downsampled semantic mask plus the label currently under the center of the camera. */
public final class SemanticFrame {
    public final long timestampNs;public final int width,height;public final byte[] labels;
    public final SemanticLabel centerLabel;public final float centerShare;public final int sourceWidth,sourceHeight;
    public final SemanticModelManager.Flavor flavor;

    public SemanticFrame(long ts,int w,int h,byte[] labels,SemanticLabel centerLabel,float centerShare,int sourceWidth,int sourceHeight,SemanticModelManager.Flavor flavor){
        this.timestampNs=ts;this.width=w;this.height=h;this.labels=labels;this.centerLabel=centerLabel;this.centerShare=centerShare;this.sourceWidth=sourceWidth;this.sourceHeight=sourceHeight;this.flavor=flavor;
    }
    public boolean validGeometry(){
        return labels!=null&&width>0&&height>0&&sourceWidth>0&&sourceHeight>0
                &&(long)width*height==labels.length&&labels.length<=1_000_000
                &&flavor!=null&&flavor!=SemanticModelManager.Flavor.NONE&&centerLabel!=null
                &&Float.isFinite(centerShare)&&centerShare>=0&&centerShare<=1;
    }
    public int rawLabelAtSource(float x,float y){
        if(!validGeometry())return -1;
        int ix=maskX(x),iy=maskY(y);return ix<0||iy<0?-1:labels[iy*width+ix]&0xff;
    }
    public SemanticLabel labelAtSource(float x,float y){int raw=rawLabelAtSource(x,y);return raw<0?SemanticLabel.UNKNOWN:SemanticLabel.fromModelIndex(raw,flavor);}
    // RGB source and camera-intrinsics dimensions may differ. Use a single normalized mapping.
    public static int pixelToMask(float pixel,int cameraExtent,int maskExtent){
        if(!Float.isFinite(pixel)||cameraExtent<=0||maskExtent<=0||pixel<0||pixel>=cameraExtent)return -1;
        return Math.min(maskExtent-1,(int)((double)pixel*maskExtent/cameraExtent));
    }
    public int maskX(float sourceX){return pixelToMask(sourceX,sourceWidth,width);}
    public int maskY(float sourceY){return pixelToMask(sourceY,sourceHeight,height);}
    public SemanticLabel labelAtCamera(float x,float y,int cameraWidth,int cameraHeight){
        if(!validGeometry())return SemanticLabel.UNKNOWN;
        return labelAtMask(pixelToMask(x,cameraWidth,width),pixelToMask(y,cameraHeight,height));
    }
    public SemanticLabel labelAtMask(int x,int y){if(!validGeometry()||x<0||y<0||x>=width||y>=height)return SemanticLabel.UNKNOWN;return SemanticLabel.fromModelIndex(labels[y*width+x]&0xff,flavor);}
}
