package com.ruoyi.system.mapper;

import java.util.List;
import java.util.Map;
import org.apache.ibatis.annotations.Param;
import com.ruoyi.system.domain.ParkEntryLog;
import com.ruoyi.system.domain.ParkEntryMaterial;
import com.ruoyi.system.domain.ParkEntryOrder;
import com.ruoyi.system.domain.ParkEntryRemind;
import com.ruoyi.system.domain.ParkEntryStep;

/**
 * 成交档案Mapper接口
 */
public interface ParkEntryMapper
{
    public List<ParkEntryOrder> selectOrderList(ParkEntryOrder order);

    public ParkEntryOrder selectOrderById(Long id);

    public Map<String, Object> selectStatistics(ParkEntryOrder order);

    public int insertOrder(ParkEntryOrder order);

    public int updateOrder(ParkEntryOrder order);

    public int deleteOrderByIds(Long[] ids);

    public int deleteStepsByOrderIds(Long[] ids);

    public int deleteMaterialsByOrderIds(Long[] ids);

    public int deleteLogsByOrderIds(Long[] ids);

    public int deleteRemindsByOrderIds(Long[] ids);

    public List<ParkEntryStep> selectStepsByOrderId(Long orderId);

    public ParkEntryStep selectStep(@Param("orderId") Long orderId, @Param("stepCode") String stepCode);

    public ParkEntryStep selectNextStep(@Param("orderId") Long orderId, @Param("stepSort") Integer stepSort);

    public ParkEntryStep selectPrevStep(@Param("orderId") Long orderId, @Param("stepSort") Integer stepSort);

    public int insertStep(ParkEntryStep step);

    public int updateStep(ParkEntryStep step);

    public List<ParkEntryMaterial> selectMaterialsByOrderId(Long orderId);

    public List<ParkEntryMaterial> selectMaterialsByOrderAndStep(@Param("orderId") Long orderId, @Param("stepCode") String stepCode);

    public ParkEntryMaterial selectMaterialById(Long id);

    public int insertMaterial(ParkEntryMaterial material);

    public int updateMaterial(ParkEntryMaterial material);

    public List<ParkEntryLog> selectLogsByOrderId(Long orderId);

    public int insertLog(ParkEntryLog log);

    public List<ParkEntryRemind> selectRemindsByOrderId(Long orderId);

    public List<ParkEntryOrder> selectDeadlineReminderCandidates();

    public ParkEntryRemind selectRemindByOrderStepType(@Param("orderId") Long orderId, @Param("stepCode") String stepCode, @Param("remindType") String remindType);

    public int insertRemind(ParkEntryRemind remind);

    public int updateRemindStatus(ParkEntryRemind remind);
}
