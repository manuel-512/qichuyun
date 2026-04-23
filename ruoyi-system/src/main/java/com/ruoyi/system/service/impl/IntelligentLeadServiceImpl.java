package com.ruoyi.system.service.impl;

import java.util.Date;
import java.util.List;
import java.util.Random;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.ruoyi.system.domain.publicity.DouyinComment;
import com.ruoyi.system.domain.publicity.IntelligentLead;
import com.ruoyi.system.domain.publicity.IntelligentLeadFollow;
import com.ruoyi.system.mapper.DouyinCommentMapper;
import com.ruoyi.system.mapper.IntelligentLeadMapper;
import com.ruoyi.system.mapper.IntelligentLeadFollowMapper;
import com.ruoyi.system.service.IIntelligentLeadService;

@Service
public class IntelligentLeadServiceImpl implements IIntelligentLeadService {

    @Autowired
    private IntelligentLeadMapper leadMapper;
    
    @Autowired
    private IntelligentLeadFollowMapper followMapper;
    
    @Autowired
    private DouyinCommentMapper commentMapper;
    
    private static final String[] INTENTION_TYPES = {"咨询", "购买意向", "合作", "普通", "其他"};
    private static final String[] ANALYSIS_REASONS = {
        "用户明确询问产品价格和购买方式，表现出较强购买意向",
        "用户在评论区多次询问产品详情，属于高意向客户",
        "用户提到想要合作，合作意向明显",
        "用户评论中包含联系方式，转化可能性高",
        "用户询问使用方法，可能有购买需求"
    };

    @Override
    public List<IntelligentLead> selectIntelligentLeadList(IntelligentLead query) {
        return leadMapper.selectIntelligentLeadList(query);
    }

    @Override
    public IntelligentLead selectIntelligentLeadById(Long id) {
        return leadMapper.selectIntelligentLeadById(id);
    }

    @Override
    public int insertIntelligentLead(IntelligentLead lead) {
        return leadMapper.insertIntelligentLead(lead);
    }

    @Override
    public int updateIntelligentLead(IntelligentLead lead) {
        return leadMapper.updateIntelligentLead(lead);
    }

    @Override
    public int deleteIntelligentLeadByIds(Long[] ids) {
        return leadMapper.deleteIntelligentLeadByIds(ids);
    }

    @Override
    public int countByStatus(String status) {
        return leadMapper.countByStatus(status);
    }

    @Override
    public int addFollowRecord(IntelligentLeadFollow follow) {
        int result = followMapper.insertFollowRecord(follow);
        if (result > 0) {
            leadMapper.incrementFollowCount(follow.getLeadId());
        }
        return result;
    }

    @Override
    public List<IntelligentLeadFollow> getFollowRecords(Long leadId) {
        return followMapper.selectFollowRecords(leadId);
    }
    
    @Override
    public int analyzeAndGenerateLeads() {
        DouyinComment query = new DouyinComment();
        query.setIsAnalyzed("0");
        List<DouyinComment> comments = commentMapper.selectDouyinCommentList(query);
        
        if (comments == null || comments.isEmpty()) {
            return 0;
        }
        
        int count = 0;
        Random random = new Random();
        
        for (DouyinComment comment : comments) {
            IntelligentLead lead = new IntelligentLead();
            lead.setLeadNo("LEAD" + System.currentTimeMillis() + UUID.randomUUID().toString().substring(0, 4).toUpperCase());
            lead.setCommentId(comment.getCommentId());
            lead.setVideoId(comment.getVideoId());
            lead.setUserId(comment.getUserId());
            lead.setUserName(comment.getUserName());
            lead.setUserAvatar(comment.getUserAvatar());
            lead.setCommentContent(comment.getCommentContent());
            
            int score = 50 + random.nextInt(50);
            lead.setIntentionScore(score);
            
            if (score >= 90) {
                lead.setIntentionType("购买意向");
            } else if (score >= 80) {
                lead.setIntentionType("咨询");
            } else if (score >= 70) {
                lead.setIntentionType("合作");
            } else if (score >= 60) {
                lead.setIntentionType("其他");
            } else {
                lead.setIntentionType("普通");
            }
            
            lead.setAiAnalysis(ANALYSIS_REASONS[random.nextInt(ANALYSIS_REASONS.length)]);
            lead.setLeadStatus("pending");
            lead.setFollowCount(0);
            
            leadMapper.insertIntelligentLead(lead);
            
            comment.setIsAnalyzed("1");
            commentMapper.updateDouyinComment(comment);
            
            count++;
        }
        
        return count;
    }
}
