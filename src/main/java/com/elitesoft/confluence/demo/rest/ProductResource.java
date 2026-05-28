package com.elitesoft.confluence.demo.rest;

import com.atlassian.confluence.pages.Attachment;
import com.atlassian.confluence.pages.AttachmentManager;
import com.atlassian.confluence.pages.Page;
import com.atlassian.confluence.pages.PageManager;
import com.atlassian.plugin.spring.scanner.annotation.imports.ComponentImport;
import com.atlassian.sal.api.transaction.TransactionCallback;
import com.atlassian.sal.api.transaction.TransactionTemplate;
import org.json.JSONException;
import org.json.JSONObject;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.ws.rs.*;
import javax.ws.rs.core.MediaType;
import javax.ws.rs.core.Response;
import java.util.ArrayList;
import java.util.List;

@Path("/products")
public class ProductResource {

    private final static Logger LOG = LoggerFactory.getLogger(ProductResource.class);
    private final PageManager pageManager;
    private final AttachmentManager attachmentManager;
    private final TransactionTemplate transactionTemplate;

    @Inject
    public ProductResource(
                           @ComponentImport PageManager pageManager,
                           @ComponentImport AttachmentManager attachmentManager,
                           @ComponentImport TransactionTemplate transactionTemplate

                           ){
        this.pageManager = pageManager;
        this.attachmentManager = attachmentManager;
        this.transactionTemplate = transactionTemplate;
    }

    @GET
    @Path("count-attachment")
    @Produces({MediaType.APPLICATION_JSON})
    public Response countAttachments(@QueryParam("pageId") Long pageId) {

        JSONObject jsonObject = new JSONObject();

        boolean success = false;
        String message = "";
        int count = 0;
        try
        {
            if (pageId == null || pageId <= 0) {
                success = false;
                message = "Missing or invalid query parameter: pageId";
            }
            else{

                Page page = pageManager.getPage(pageId);

                if (page == null) {
                    success = false;
                    message = "Page not found: " + pageId;
                }
                else {
                    List<Attachment> attachments = attachmentManager.getLatestVersionsOfAttachments(page);

                    success = true;
                    count = attachments.size();
                }

            }

        } catch (JSONException e) {
            LOG.error("Unable to create a JSON object based on this object", e);
        }

        jsonObject.put("status", success);
        jsonObject.put("count", count);
        jsonObject.put("message", message);

        return Response.ok(jsonObject.toString()).build();

    }

    @PUT
    @Path("/delete-attachment")
    public Response deleteAllAttachments(@QueryParam("pageId") Long pageId) {
        final boolean[] success = {false};
        final String[] message = {""};
        final int[] deletedCount = {0};

        if (pageId == null || pageId <= 0) {
            success[0] = false;
            message[0] = "Missing or invalid query parameter: pageId";
        }
        else {
            long entityId = Long.parseLong(transactionTemplate.execute(new TransactionCallback()
            {
                @Override
                public Object doInTransaction() {
                    try {

                        Page page = pageManager.getPage(pageId);
                        if (page == null) {
                            success[0] = false;
                            message[0] = "Page not found: " + pageId;
                        }
                        else {
                            success[0] = true;
                            List<Attachment> pageAttachments = new ArrayList<>(page.getAttachments());

                            // Remove attachments from temp entity and delete it
                            for (int i = 0; i < pageAttachments.size(); i++) {
                                Attachment attachment = pageAttachments.get(i);

                                LOG.info("Removing file  " + attachment.getTitle());
                                page.removeAttachment(attachment);

                                deletedCount[0]++;
                            }
                        }
                    } catch (Exception ex) {
                        LOG.error("Error while removing files: " + ex.getMessage());
                        return 0;
                    }

                    return 1;

                }

            }).toString());
        }

        JSONObject thisObject = new JSONObject();
        try {
            thisObject.put("success", success[0]);
            thisObject.put("message", message[0]);
            thisObject.put("deletedCount", deletedCount[0]);
        } catch (JSONException e) {
            LOG.error("Unable to create a JSON object based on this object", e);
        }

        return Response.ok(thisObject.toString()).build();
    }
}
