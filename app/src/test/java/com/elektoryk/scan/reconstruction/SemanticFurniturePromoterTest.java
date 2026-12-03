package com.elektoryk.scan.reconstruction;

import com.elektoryk.scan.model.*;
import org.junit.Test;
import java.util.Arrays;
import static org.junit.Assert.*;

public class SemanticFurniturePromoterTest {
    private ApartmentPlan plan(){
        ApartmentPlan p=new ApartmentPlan(); p.floorY=0; p.ceilingY=3;
        RoomZone r=new RoomZone(); r.minX=0;r.maxX=5;r.minZ=0;r.maxZ=5;p.rooms.add(r);return p;
    }
    private SemanticEntity entity(SemanticEntity.Type type){
        SemanticEntity e=new SemanticEntity();e.type=type;e.confidence=.9;e.observations=3;
        e.minX=1;e.maxX=1.6;e.minY=.1;e.maxY=.9;e.minZ=1;e.maxZ=1.5;return e;
    }
    private void apply(ApartmentPlan p,SemanticEntity... e){new SemanticFurniturePromoter().apply(p,Arrays.asList(e));}
    @Test public void specificTypes(){
        SemanticEntity.Type[] input={SemanticEntity.Type.TELEVISION,SemanticEntity.Type.SINK,SemanticEntity.Type.TOILET,SemanticEntity.Type.SHOWER,SemanticEntity.Type.BATHTUB};
        FurnitureItem.Type[] output={FurnitureItem.Type.TV,FurnitureItem.Type.SINK,FurnitureItem.Type.TOILET,FurnitureItem.Type.SHOWER,FurnitureItem.Type.BATHTUB};
        ApartmentPlan p=plan();for(int i=0;i<input.length;i++){apply(p,entity(input[i]));assertEquals(output[i],p.furniture.get(i).type);}
    }
    @Test public void rejectsInvalid(){
        ApartmentPlan p=plan();SemanticEntity a=entity(SemanticEntity.Type.TOILET);a.maxX=6;
        SemanticEntity b=entity(SemanticEntity.Type.CHAIR);b.maxY=b.minY;
        SemanticEntity c=entity(SemanticEntity.Type.CHAIR);c.confidence=Double.NaN;
        SemanticEntity d=entity(SemanticEntity.Type.CHAIR);d.rotationDeg=Double.POSITIVE_INFINITY;
        SemanticEntity e=entity(SemanticEntity.Type.CHAIR);e.minX=10;e.maxX=11;
        SemanticEntity f=entity(SemanticEntity.Type.CHAIR);f.id="";
        apply(p,a,b,c,d,e,f,entity(SemanticEntity.Type.OBJECT));assertTrue(p.furniture.isEmpty());
    }
    @Test public void preservesIdentityAndLock(){
        ApartmentPlan p=plan();SemanticEntity a=entity(SemanticEntity.Type.CHAIR);
        apply(p,a,a);assertEquals(1,p.furniture.size());FurnitureItem item=p.furniture.get(0);item.locked=true;
        double x=item.x;a.minX+=.2;a.maxX+=.2;apply(p,a);assertEquals(x,item.x,0);
        apply(p,entity(SemanticEntity.Type.CHAIR));assertEquals(2,p.furniture.size());
    }
    @Test public void placementUsesWallEvidence(){
        ApartmentPlan p=plan();SemanticEntity e=entity(SemanticEntity.Type.TELEVISION);
        e.minY=.8;e.maxY=1.6;
        apply(p,e);assertEquals("FLOOR",p.furniture.get(0).placement);
        PlanWallSegment wall=new PlanWallSegment();wall.x1=0;wall.x2=5;wall.z1=wall.z2=1;p.walls.add(wall);
        apply(p,e);assertEquals("WALL",p.furniture.get(0).placement);
        e.minY=.1;e.maxY=.9;apply(p,e);assertEquals("FLOOR",p.furniture.get(0).placement);
    }
}
