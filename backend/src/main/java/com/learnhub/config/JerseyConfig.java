package com.learnhub.config;

import com.learnhub.live.LivePlayResource;
import com.learnhub.live.LiveQuizResource;
import com.learnhub.api.AdminResource;
import com.learnhub.api.AttemptResource;
import com.learnhub.api.AuthResource;
import com.learnhub.api.CategoryResource;
import com.learnhub.api.CertificateResource;
import com.learnhub.api.CourseResource;
import com.learnhub.api.CourseReviewResource;
import com.learnhub.api.HealthResource;
import com.learnhub.api.LessonResource;
import com.learnhub.api.LiveClassResource;
import com.learnhub.api.MediaFileResource;
import com.learnhub.api.PaymentResource;
import com.learnhub.api.CourseAnnouncementResource;
import com.learnhub.api.LessonQuestionResource;
import com.learnhub.api.QuestionResource;
import com.learnhub.api.MeResource;
import com.learnhub.api.QuizResource;
import com.learnhub.api.TrainerCourseResource;
import com.learnhub.api.TrainerDashboardResource;
import com.learnhub.api.TrainerLessonResource;
import com.learnhub.api.TrainerModuleResource;
import com.learnhub.api.TrainerQuizResource;
import com.learnhub.api.PublicResource;
import com.learnhub.api.TutorResource;
import com.learnhub.exception.ApiExceptionMapper;
import com.learnhub.exception.JsonErrorMapper;
import com.learnhub.exception.UnexpectedExceptionMapper;
import com.learnhub.exception.ValidationExceptionMapper;
import com.learnhub.exception.WebApplicationExceptionMapper;
import org.glassfish.jersey.media.multipart.MultiPartFeature;
import org.glassfish.jersey.server.ResourceConfig;
import org.glassfish.jersey.server.ServerProperties;
import org.glassfish.jersey.server.filter.RolesAllowedDynamicFeature;
import org.springframework.stereotype.Component;

/**
 * JAX-RS application, served by Jersey under {@code /api} (spring.jersey.application-path).
 *
 * <p>Resources are registered explicitly: Jersey package scanning does not work inside
 * a Spring Boot executable jar. Add every new resource class here.</p>
 */
@Component
public class JerseyConfig extends ResourceConfig {

    public JerseyConfig() {
        // Resources
        register(HealthResource.class);
        register(AuthResource.class);
        register(MediaFileResource.class);
        register(MeResource.class);
        register(CategoryResource.class);
        register(CourseResource.class);
        register(LessonResource.class);
        register(TrainerCourseResource.class);
        register(TrainerModuleResource.class);
        register(TrainerLessonResource.class);
        register(TrainerQuizResource.class);
        register(QuizResource.class);
        register(AttemptResource.class);
        register(CertificateResource.class);
        register(TrainerDashboardResource.class);
        register(AdminResource.class);
        register(TutorResource.class);
        register(PublicResource.class);
        register(CourseReviewResource.class);
        register(PaymentResource.class);
        register(LessonQuestionResource.class);
        register(QuestionResource.class);
        register(CourseAnnouncementResource.class);
        register(LiveClassResource.class);
        register(LiveQuizResource.class);
        register(LivePlayResource.class);

        // Features
        register(MultiPartFeature.class);          // multipart/form-data uploads
        register(RolesAllowedDynamicFeature.class); // @RolesAllowed / @PermitAll on resources

        // Error handling (JSON bodies)
        register(ApiExceptionMapper.class);
        register(ValidationExceptionMapper.class);
        register(JsonErrorMapper.class);
        register(WebApplicationExceptionMapper.class);
        register(UnexpectedExceptionMapper.class);

        // Return the validation errors to the client instead of an empty 400
        property(ServerProperties.BV_SEND_ERROR_IN_RESPONSE, true);
    }
}
