package com.ruoyi.system.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * Customer industry chain position.
 */
public class CustomerIndustryChain extends BaseEntity
{
    private static final long serialVersionUID = 1L;

    /** Primary key */
    private Long id;

    /** Customer id (fk customer_info.id) */
    private Long customerId;

    /** Industry chain description */
    private String chainText;

    /** Upstream node label */
    private String upstreamNode;

    /** Downstream node label */
    private String downstreamNode;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getCustomerId() { return customerId; }
    public void setCustomerId(Long customerId) { this.customerId = customerId; }

    public String getChainText() { return chainText; }
    public void setChainText(String chainText) { this.chainText = chainText; }

    public String getUpstreamNode() { return upstreamNode; }
    public void setUpstreamNode(String upstreamNode) { this.upstreamNode = upstreamNode; }

    public String getDownstreamNode() { return downstreamNode; }
    public void setDownstreamNode(String downstreamNode) { this.downstreamNode = downstreamNode; }
}
