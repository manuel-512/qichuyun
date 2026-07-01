delete fl from factory_lead fl
inner join factory_lead_task t on t.id = fl.task_id
left join factory_lead_profile p on p.lead_id = fl.id
where p.id is null
  and fl.distance_meters is not null
  and t.radius_meters is not null
  and fl.distance_meters > t.radius_meters;
