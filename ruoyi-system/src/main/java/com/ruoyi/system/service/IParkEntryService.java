package com.ruoyi.system.service;

import java.util.List;
import java.util.Map;
import com.ruoyi.system.domain.ParkEntryMaterial;
import com.ruoyi.system.domain.ParkEntryOrder;
import com.ruoyi.system.domain.ParkEntryStep;

/**
 * 成交档案Service接口
 */
public interface IParkEntryService
{
    String TYPE_DEADLINE_PREFIX = "park_entry_deadline_";

    public List<ParkEntryOrder> selectOrderList(ParkEntryOrder order);

    public ParkEntryOrder selectOrderById(Long id);

    public Map<String, Object> selectStatistics(ParkEntryOrder order);

    public int insertOrder(ParkEntryOrder order, Long operatorId, String operatorName);

    public int updateOrder(ParkEntryOrder order, Long operatorId, String operatorName);

    public int deleteOrderByIds(Long[] ids);

    public int saveStep(ParkEntryStep step, Long operatorId, String operatorName);

    public int completeStep(ParkEntryStep step, Long operatorId, String operatorName);

    public int rejectStep(ParkEntryStep step, Long operatorId, String operatorName);

    public int saveMaterial(ParkEntryMaterial material, Long operatorId, String operatorName);

    public int remindUpcomingDeadlines();

    public boolean isParkEntryReminderType(String businessType);
}
