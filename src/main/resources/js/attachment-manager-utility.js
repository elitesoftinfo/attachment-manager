(function($){
    $(function () {

        // Append dialog when page is loaded
        $("body").append(EliteSoft.Confluence.AttachmentManager.Templates.attachmentManagerDialog({}));

        $("#delete-all-attachments-action").ready(function() {
            $("#delete-all-attachments-action").on("click", function(e) {

                e.preventDefault();

                var $attachmentManagerDialog = $("#elitesoft-attachment-manager-dialog");
                AJS.dialog2($attachmentManagerDialog).show();
                loadAttachmentCount();
                $(".message", $attachmentManagerDialog).html("");

            });
        });

        // Close button
        $("body").on("click", "#attachment-confirmation-close-button", function(event){
            event.preventDefault();
            var $attachmentManagerDialog = $("#elitesoft-attachment-manager-dialog");
            AJS.dialog2($attachmentManagerDialog).hide();
        });

        // Delete button
        $("body").on("click", "#attachment-confirmation-delete-button", function(event){
            event.preventDefault();
            handleDeleteAllAttachmentsClick();
        });


        async function fetchAttachmentCount(pageId) {

            const url = AJS.contextPath()
                + "/rest/elitesoft-product-services/1.0/products/count-attachment?pageId="
                + encodeURIComponent(pageId);

            const response = await fetch(url, {
                method: "GET",
                headers: {
                    "Accept": "application/json"
                }
            });

            if (!response.ok) {
                throw new Error("Failed to fetch attachment count. Status: " + response.status);
            }

            return await response.json();
        }

        async function loadAttachmentCount() {

            const $loading = $("#attachments-loading");

            try {

                $loading.show();
                const data = await fetchAttachmentCount(AJS.params.pageId);

                console.log("Attachment count:", data.count);

                let message = data.count + (data.count === 1? " attachment" : " attachments");

                document.getElementById("total-attachments").innerText = "";

                let $attachmentManagerDialog = $("#elitesoft-attachment-manager-dialog");
                $(".message", $attachmentManagerDialog).html("Are you sure you want to delete " + message + " from this page?");

            } catch (error) {
                console.error(error);
            }
            finally {
                $loading.hide();
            }
        }

        async function deleteAllAttachments(pageId) {
            const url = AJS.contextPath()
                + "/rest/elitesoft-product-services/1.0/products/delete-attachment?pageId="
                + encodeURIComponent(pageId);

            const response = await fetch(url, {
                method: "PUT",
                headers: {
                    "Accept": "application/json"
                }
            });

            const data = await response.json();

            if (!response.ok) {
                throw new Error(data.error || "Failed to delete attachments");
            }

            return data;
        }

        async function handleDeleteAllAttachmentsClick() {
            const pageId = AJS.params.pageId;
            const $loading = $("#attachments-loading");
            let $attachmentManagerDialog = $("#elitesoft-attachment-manager-dialog");

            try {
                $loading.show();
                $("#total-attachments", $attachmentManagerDialog).html('');
                $(".message", $attachmentManagerDialog).html('Deleting...');

                const result = await deleteAllAttachments(pageId);

                if(result.success){
                    let count = result.deletedCount;
                    let message = count + (count === 1 ? " attachment was" : " attachments were") + " deleted successfully."
                    $(".message", $attachmentManagerDialog).html(message);
                }
                else{
                    let message = "Deleted fail."
                    $(".message", $attachmentManagerDialog).html(message);
                }
                console.log(result);

            } catch (error) {
                console.error(error);
                let message = "Deleted fail."
                $(".message", $attachmentManagerDialog).html(message);
            }
            finally {
                $loading.hide();
            }
        }


    });
}(AJS.$));
