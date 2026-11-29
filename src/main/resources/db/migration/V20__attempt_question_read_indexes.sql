CREATE INDEX question_asset_version_order_idx
ON question_asset(question_version_id,target,option_code,position,id);
