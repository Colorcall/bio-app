package cn.iocoder.yudao.module.plant.dal.dataobject.quadrat;

import cn.iocoder.yudao.framework.tenant.core.db.TenantBaseDO;
import com.baomidou.mybatisplus.annotation.KeySequence;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.ToString;

@TableName("plant_quadrat_species")
@KeySequence("plant_quadrat_species_seq")
@Data
@EqualsAndHashCode(callSuper = true)
@ToString(callSuper = true)
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class PlantQuadratSpeciesDO extends TenantBaseDO {

    @TableId
    private Long id;

    private Long quadratId;

    private Integer type;

    private Integer plantId;

    private String plantNameCn;

    private String plantNameLat;

    private String remark;

    public Long getId() {
        return this.id;
    }

    public Long getQuadratId() {
        return this.quadratId;
    }

    public Integer getType() {
        return this.type;
    }

    public Integer getPlantId() {
        return this.plantId;
    }

    public String getPlantNameCn() {
        return this.plantNameCn;
    }

    public String getPlantNameLat() {
        return this.plantNameLat;
    }
}
