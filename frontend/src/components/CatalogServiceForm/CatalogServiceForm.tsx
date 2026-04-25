import { useAppForm } from "@/config/use-app-form";
import { CatalogServiceUpdateRequest, CatalogServiceUpdateRequestSchema } from "@/models/CatalogService";

type Props = {
  title: string;
  defaultValues: CatalogServiceUpdateRequest;
  onSubmit: (value: CatalogServiceUpdateRequest) => void;
  submitError: Error | null;
  showActiveField?: boolean;
};

export const CatalogServiceForm = ({
  title,
  defaultValues,
  onSubmit,
  submitError,
  showActiveField = false,
}: Props) => {
  const formData = useAppForm({
    defaultValues,
    validators: {
      onChange: CatalogServiceUpdateRequestSchema,
    },
    onSubmit: async ({ value }) => onSubmit(value),
  });

  return (
    <>
      <h1>{title}</h1>
      <formData.AppForm>
        <formData.FormContainer extraError={submitError}>
          <formData.AppField name="name" children={(field) => <field.TextField label="Name" />} />
          <formData.AppField
            name="durationMinutes"
            children={(field) => <field.NumberField label="Duration in minutes" />}
          />
          <formData.AppField name="price" children={(field) => <field.TextField label="Price" />} />
          {showActiveField && (
            <formData.AppField name="active" children={(field) => <field.CheckboxField label="Active" />} />
          )}
        </formData.FormContainer>
      </formData.AppForm>
    </>
  );
};
