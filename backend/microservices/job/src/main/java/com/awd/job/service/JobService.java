package com.awd.job.service;

import com.awd.job.dto.JobRequest;
import com.awd.job.dto.JobResponse;
import com.awd.job.entity.Job;
import com.awd.job.exception.ResourceNotFoundException;
import com.awd.job.mapper.JobMapper;
import com.awd.job.messaging.JobCreatedEvent;
import com.awd.job.repository.JobRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class JobService {

    private final JobRepository jobRepository;
    private final CategoryService categoryService;
    private final ApplicationEventPublisher eventPublisher;

    public JobService(JobRepository jobRepository, CategoryService categoryService,
                      ApplicationEventPublisher eventPublisher) {
        this.jobRepository = jobRepository;
        this.categoryService = categoryService;
        this.eventPublisher = eventPublisher;
    }

    /** Lists jobs, optionally filtered by availability and/or category. */
    @Transactional(readOnly = true)
    public List<JobResponse> search(Boolean available, Long categoryId) {
        if (categoryId != null) {
            categoryService.getCategory(categoryId); // 404 if the category does not exist
        }
        return jobRepository.search(available, categoryId).stream().map(JobMapper::toResponse).toList();
    }

    @Transactional(readOnly = true)
    public JobResponse findById(Long id) {
        return JobMapper.toResponse(getJob(id));
    }

    public JobResponse create(JobRequest request) {
        Job job = new Job();
        JobMapper.updateEntity(job, request, categoryService.getCategory(request.categoryId()));
        Job saved = jobRepository.save(job);

        // Atelier 4 : annoncer le nouveau job (envoyé à RabbitMQ après le commit, voir JobProducer)
        eventPublisher.publishEvent(new JobCreatedEvent(saved.getId(), saved.getName(), saved.getDescription(),
                saved.isAvailable(), saved.getDate(), saved.getCategory().getName()));

        return JobMapper.toResponse(saved);
    }

    public JobResponse update(Long id, JobRequest request) {
        Job job = getJob(id);
        JobMapper.updateEntity(job, request, categoryService.getCategory(request.categoryId()));
        return JobMapper.toResponse(job);
    }

    /** Opens or closes a job without sending the whole object. */
    public JobResponse setAvailability(Long id, boolean available) {
        Job job = getJob(id);
        job.setAvailable(available);
        return JobMapper.toResponse(job);
    }

    public void delete(Long id) {
        jobRepository.delete(getJob(id));
    }

    private Job getJob(Long id) {
        return jobRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Job", id));
    }
}