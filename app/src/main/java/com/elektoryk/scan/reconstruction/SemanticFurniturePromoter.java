package com.elektoryk.scan.reconstruction;

import com.elektoryk.scan.model.ApartmentPlan;
import com.elektoryk.scan.model.FurnitureItem;
import com.elektoryk.scan.model.RoomZone;
import com.elektoryk.scan.model.PlanWallSegment;
import com.elektoryk.scan.model.RoomFootprint;
import com.elektoryk.scan.model.SemanticEntity;

import java.util.List;

/** Turns stable semantic 3D entities into editable Digital Twin furniture/objects. */
public final class SemanticFurniturePromoter {
    public void apply(ApartmentPlan plan,List<SemanticEntity> entities){
        if(plan==null||entities==null)return;
        for(SemanticEntity e:entities){
            if(e==null||e.type==null||e.id==null||e.id.trim().isEmpty()||e.visualOnly||!Double.isFinite(e.confidence)||e.confidence<.52||e.confidence>1||e.observations<2)continue;
            FurnitureItem.Type ft=map(e.type);if(ft==null)continue;
            double w=e.widthM(),d=e.depthM(),h=e.heightM();
            if(!validDimensions(e,w,d,h))continue;
            double x=e.centerX(),z=e.centerZ();
            if(!Double.isFinite(x)||!Double.isFinite(z)||!Double.isFinite(e.minY)||!Double.isFinite(e.rotationDeg)||!Double.isFinite(plan.floorY))continue;
            double y=e.minY-plan.floorY;
            if(!Double.isFinite(y)||y<-.25||y>4.0)continue;
            double roomHeight=plan.ceilingY-plan.floorY;
            if(Double.isFinite(roomHeight)&&roomHeight>1.0&&y+h>roomHeight+.25)continue;
            RoomZone r=roomAt(plan,x,z);
            if(r==null)continue;
            // Identity must follow the persistent semantic track, not a proximity radius. The old
            // 38 cm de-duplication silently discarded legitimate neighbouring chairs/nightstands.
            // It also made repeated promotion unable to refine the same object deterministically.
            FurnitureItem f=findBySemanticId(plan,e.id);
            if(f==null){
                // Backward compatibility for plans created before sourceSemanticId existed: avoid
                // creating one duplicate beside an old SEMANTIC_* item, but never use proximity to
                // suppress two new scanner tracks.
                if(hasLegacyNearby(plan,x,z,ft,.22))continue;
                f=new FurnitureItem();f.sourceSemanticId=e.id;plan.furniture.add(f);
            }
            // A user can lock an auto-created item in the editor to freeze manual corrections.
            if(f.locked)continue;
            f.type=ft;f.name=e.label;f.assetKey="SEMANTIC_"+e.type.name();
            f.x=x;f.z=z;f.y=Math.max(0,y);f.widthM=w;f.depthM=d;f.heightM=h;f.rotationDeg=e.rotationDeg;
            f.blocksElectricalPlacement=e.type!=SemanticEntity.Type.CURTAIN&&e.type!=SemanticEntity.Type.LAMP;
            f.placement=placement(plan,e,x,z,y);
            f.roomId=r.id;
        }
    }
    /** Conservative bounds for automatic promotion, not manual-editor size limits. */
    static boolean validDimensions(SemanticEntity e,double w,double d,double h){
        if(!Double.isFinite(w)||!Double.isFinite(d)||!Double.isFinite(h)||w<=0||d<=0||h<=0||w>4.5||d>4.5||h>3.6)return false;
        if(!Double.isFinite(e.minX)||!Double.isFinite(e.maxX)||!Double.isFinite(e.minY)||!Double.isFinite(e.maxY)||!Double.isFinite(e.minZ)||!Double.isFinite(e.maxZ)||e.maxX<e.minX||e.maxY<e.minY||e.maxZ<e.minZ)return false;
        switch(e.type){
            case TOILET: return w<=1.5&&d<=1.8&&h<=1.8;
            case SINK: return w<=2.5&&d<=1.5&&h<=1.8;
            case BATHTUB: return w<=3.0&&d<=3.0&&h<=1.5;
            case SHOWER: return w<=3.0&&d<=3.0&&h<=3.6;
            case TELEVISION: return w<=3.5&&d<=1.5&&h<=2.5;
            default: return true;
        }
    }
    static String placement(ApartmentPlan plan,SemanticEntity e,double x,double z,double y){
        // A semantic class alone cannot establish mounting. Require a nearby wall plus
        // elevation for TV/shelf/sink; mirror/radiator may extend down to floor level.
        switch(e.type){
            case TELEVISION: case SHELF: case SINK: if(y<.25)return "FLOOR";break;
            case MIRROR: case RADIATOR: break;
            default: return "FLOOR";
        }
        double angle=Math.toRadians(e.rotationDeg),ux=Math.cos(angle),uz=Math.sin(angle);
        for(PlanWallSegment wall:plan.walls){
            if(wall==null)continue;
            double dx=wall.x2-wall.x1,dz=wall.z2-wall.z1,len=Math.hypot(dx,dz);
            if(!Double.isFinite(len)||len<.2)continue;
            double tx=dx/len,tz=dz/len,nx=-tz,nz=tx;
            double along=(x-wall.x1)*tx+(z-wall.z1)*tz;
            if(!Double.isFinite(along)||along<-.15||along>len+.15)continue;
            double halfNormal=.5*(Math.abs(nx*ux+nz*uz)*e.widthM()+Math.abs(-nx*uz+nz*ux)*e.depthM());
            double distance=Math.abs((x-wall.x1)*nx+(z-wall.z1)*nz);
            double thickness=Double.isFinite(wall.thicknessM)?Math.max(0,Math.min(.5,wall.thicknessM)):0;
            if(Double.isFinite(distance)&&Double.isFinite(halfNormal)&&distance<=halfNormal+thickness*.5+.15&&distance>=Math.max(0,halfNormal-thickness*.5-.15))return "WALL";
        }
        return "FLOOR";
    }
    private FurnitureItem.Type map(SemanticEntity.Type t){
        switch(t){
            case CABINET:case DRAWERS:return FurnitureItem.Type.CABINET;
            case WARDROBE:return FurnitureItem.Type.WARDROBE;
            case BED:return FurnitureItem.Type.BED;
            case SOFA:case ARMCHAIR:return FurnitureItem.Type.SOFA;
            case TABLE:return FurnitureItem.Type.TABLE;
            case DESK:return FurnitureItem.Type.DESK;
            case SINK:return FurnitureItem.Type.SINK;
            case TOILET:return FurnitureItem.Type.TOILET;
            case SHOWER:return FurnitureItem.Type.SHOWER;
            case BATHTUB:return FurnitureItem.Type.BATHTUB;
            case REFRIGERATOR:return FurnitureItem.Type.FRIDGE;
            case WASHER:return FurnitureItem.Type.WASHER;
            case OVEN:return FurnitureItem.Type.OVEN;
            case TELEVISION:return FurnitureItem.Type.TV;
            case MICROWAVE:case STOVE:case DISHWASHER:return FurnitureItem.Type.APPLIANCE;
            case CHAIR:case STOOL:return FurnitureItem.Type.CHAIR;
            case RADIATOR:return FurnitureItem.Type.RADIATOR;
            case MIRROR:return FurnitureItem.Type.MIRROR;
            case SHELF:case BOOKCASE:return FurnitureItem.Type.SHELF;
            case BENCH:case BICYCLE:case STAIRS:case COLUMN:
            case CURTAIN:case LAMP:case COMPUTER:return FurnitureItem.Type.CUSTOM;
            case OBJECT:return null;
            default:return null;
        }
    }
    private FurnitureItem findBySemanticId(ApartmentPlan p,String id){
        if(id==null||id.length()==0)return null;for(FurnitureItem f:p.furniture)if(f!=null&&id.equals(f.sourceSemanticId))return f;return null;
    }
    private boolean hasLegacyNearby(ApartmentPlan p,double x,double z,FurnitureItem.Type t,double r){
        for(FurnitureItem f:p.furniture)if(f!=null&&(f.type==t||legacyTypeMatches(f.type,t))&&(f.sourceSemanticId==null||f.sourceSemanticId.length()==0)&&f.assetKey!=null&&f.assetKey.startsWith("SEMANTIC_")&&Math.hypot(f.x-x,f.z-z)<r)return true;return false;
    }
    private boolean legacyTypeMatches(FurnitureItem.Type old,FurnitureItem.Type current){return old==FurnitureItem.Type.APPLIANCE&&current==FurnitureItem.Type.TV||old==FurnitureItem.Type.SANITARY&&(current==FurnitureItem.Type.SINK||current==FurnitureItem.Type.TOILET||current==FurnitureItem.Type.SHOWER||current==FurnitureItem.Type.BATHTUB);}
    private RoomZone roomAt(ApartmentPlan p,double x,double z){for(RoomZone r:p.rooms)if(RoomFootprint.contains(p,r,x,z))return r;return null;}
}
